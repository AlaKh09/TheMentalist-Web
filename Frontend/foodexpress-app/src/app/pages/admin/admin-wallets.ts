import { Component, computed, inject, input, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatTooltipModule } from '@angular/material/tooltip';
import { MatIconModule } from '@angular/material/icon';
import { Observable, catchError, firstValueFrom, of } from 'rxjs';
import { NotificationService } from '../../core/notification.service';
import { Livreur, PortefeuilleResponse, TransactionResponse } from '../../models';
import { LivraisonService } from '../../services/livraison.service';
import { PortefeuilleService } from '../../services/portefeuille.service';
import { Colonne, DataTable } from '../../shared/components/data-table';
import { EmptyState } from '../../shared/components/empty-state';
import { Loading } from '../../shared/components/loading';
import { PrixPipe } from '../../shared/pipes/prix.pipe';
import { OperationResultat, TypeOperation, WalletOperationDialog } from './wallet-operation-dialog';

/** ADMIN : portefeuille et transactions de n'importe quel livreur */
@Component({
  selector: 'fx-admin-wallets',
  imports: [MatButtonModule, MatIconModule, MatTooltipModule, DataTable, Loading, EmptyState, PrixPipe],
  template: `
    <div class="page">
      <div class="page-titre">
        <div>
          <h1><mat-icon>account_balance_wallet</mat-icon>Portefeuilles</h1>
          <p>Solde total : <span class="prix">{{ soldeTotal() | prix }}</span></p>
        </div>
      </div>
      @if (chargement()) {
        <fx-chargement />
      } @else {
        <div class="carte">
          <fx-table [colonnes]="colonnes" [donnees]="lignes()" [actions]="actions" messageVide="Aucun portefeuille (créé au premier gain d'un livreur)" />
        </div>

        @if (selection(); as p) {
          <div class="carte detail">
            <h2>Transactions du livreur n° {{ p.livreurId }} — solde <span class="prix">{{ p.solde | prix }}</span></h2>
            @if (chargementTx()) {
              <fx-chargement />
            } @else if (transactions().length) {
              <fx-table [colonnes]="colonnesTx" [donnees]="transactions()" messageVide="Aucune transaction" />
            } @else {
              <fx-vide icone="receipt" message="Aucune transaction" />
            }
          </div>
        }
      }
      <ng-template #actions let-p>
        <button mat-icon-button (click)="voir(p)" matTooltip="Transactions"><mat-icon>list</mat-icon></button>
        <button mat-icon-button (click)="operation(p, 'ajustement')" matTooltip="Ajustement (crédit / débit)"><mat-icon>tune</mat-icon></button>
        <button mat-icon-button (click)="operation(p, 'retrait')" [disabled]="p.solde <= 0" matTooltip="Retrait">
          <mat-icon>payments</mat-icon>
        </button>
      </ng-template>
    </div>
  `,
  styles: `.detail { margin-top: 1.25rem; } h2 { font-size: 1.1rem; }`,
})
export class AdminWalletsPage {
  private readonly portefeuilleService = inject(PortefeuilleService);
  private readonly livraisonService = inject(LivraisonService);

  /** ?livreur=ID (lien depuis la page Livreurs) */
  readonly livreur = input<string>();

  protected readonly colonnes: Colonne[] = [
    { cle: 'id', libelle: 'N°' },
    { cle: 'livreurId', libelle: 'Livreur' },
    { cle: 'vehicule', libelle: 'Véhicule', type: 'enum' },
    { cle: 'solde', libelle: 'Solde', type: 'prix' },
    { cle: 'nombreTransactions', libelle: 'Transactions' },
    { cle: 'dateCreation', libelle: 'Créé le', type: 'date' },
  ];
  protected readonly colonnesTx: Colonne[] = [
    { cle: 'id', libelle: 'N°' },
    { cle: 'type', libelle: 'Type', type: 'enum' },
    { cle: 'montant', libelle: 'Montant', type: 'prix' },
    { cle: 'livraisonId', libelle: 'Livraison' },
    { cle: 'description', libelle: 'Description' },
    { cle: 'dateTransaction', libelle: 'Date', type: 'date' },
  ];
  protected readonly chargement = signal(true);
  protected readonly chargementTx = signal(false);
  private readonly portefeuilles = signal<PortefeuilleResponse[]>([]);
  private readonly livreurs = signal<Livreur[]>([]);
  protected readonly selection = signal<PortefeuilleResponse | null>(null);
  protected readonly transactions = signal<TransactionResponse[]>([]);

  protected readonly lignes = computed(() => {
    const vehicules = new Map(this.livreurs().map((l) => [l.id, l.typeVehicule]));
    return this.portefeuilles().map((p) => ({ ...p, vehicule: vehicules.get(p.livreurId) ?? null }));
  });
  protected readonly soldeTotal = computed(() => this.portefeuilles().reduce((t, p) => t + (p.solde ?? 0), 0));

  private readonly notification = inject(NotificationService);
  private readonly dialog = inject(MatDialog);

  constructor() {
    void this.charger();
  }

  /** Ajustement ou retrait, puis rechargement de la liste (et des transactions affichées) */
  protected operation(p: PortefeuilleResponse, type: TypeOperation): void {
    this.dialog
      .open(WalletOperationDialog, { data: { type, portefeuille: p } })
      .afterClosed()
      .subscribe((res?: OperationResultat) => {
        if (!res) return;
        const appel: Observable<unknown> =
          res.type === 'ajustement'
            ? this.portefeuilleService.ajuster(p.livreurId, res.requete)
            : this.portefeuilleService.retirer(p.livreurId, res.requete);
        appel.subscribe(async () => {
          this.notification.succes(res.type === 'ajustement' ? 'Ajustement enregistré' : 'Retrait enregistré');
          await this.charger();
          const maj = this.portefeuilles().find((x) => x.livreurId === p.livreurId);
          if (maj && this.selection()?.livreurId === p.livreurId) this.voir(maj);
        });
      });
  }

  protected voir(p: PortefeuilleResponse): void {
    this.selection.set(p);
    this.chargementTx.set(true);
    this.portefeuilleService.transactions(p.livreurId).subscribe({
      next: (tx) => {
        this.transactions.set(tx);
        this.chargementTx.set(false);
      },
      error: () => this.chargementTx.set(false),
    });
  }

  private async charger(): Promise<void> {
    try {
      const [portefeuilles, livreurs] = await Promise.all([
        firstValueFrom(this.portefeuilleService.lister()),
        firstValueFrom(this.livraisonService.livreurs().pipe(catchError(() => of([] as Livreur[])))),
      ]);
      this.portefeuilles.set(portefeuilles);
      this.livreurs.set(livreurs);
      const demande = Number(this.livreur());
      const cible = portefeuilles.find((p) => p.livreurId === demande);
      if (cible) this.voir(cible);
    } catch {
      // erreur déjà affichée par l'intercepteur
    } finally {
      this.chargement.set(false);
    }
  }
}
