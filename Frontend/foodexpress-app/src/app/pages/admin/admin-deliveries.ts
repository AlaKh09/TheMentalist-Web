import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatIconModule } from '@angular/material/icon';
import { MatTooltipModule } from '@angular/material/tooltip';
import { Observable, catchError, forkJoin, of } from 'rxjs';
import { NotificationService } from '../../core/notification.service';
import { CommandeResponse, LivraisonResponse } from '../../models';
import { CommandeService } from '../../services/commande.service';
import { LivraisonService } from '../../services/livraison.service';
import { ConfirmDialog } from '../../shared/components/confirm-dialog';
import { Colonne, DataTable } from '../../shared/components/data-table';
import { Loading } from '../../shared/components/loading';
import { PrixPipe } from '../../shared/pipes/prix.pipe';

/** ADMIN : toutes les livraisons ; créer/assigner pour une commande CONFIRMEE, démarrer, terminer */
@Component({
  selector: 'fx-admin-deliveries',
  imports: [RouterLink, MatButtonModule, MatIconModule, MatTooltipModule, DataTable, Loading, PrixPipe],
  template: `
    <div class="page">
      <div class="page-titre">
        <div>
          <h1><mat-icon>local_shipping</mat-icon>Livraisons</h1>
          <p>Le livreur assigné est le premier livreur disponible</p>
        </div>
      </div>
      @if (chargement()) {
        <fx-chargement />
      } @else {
        @if (aLivrer().length) {
          <div class="carte a-livrer">
            <h2>Commandes confirmées sans livraison</h2>
            @for (c of aLivrer(); track c.id) {
              <div class="ligne">
                <a [routerLink]="['/commandes', c.id]">Commande n° {{ c.id }}</a>
                <span class="texte-gris">{{ c.adresseLivraison }}</span>
                <span class="prix">{{ c.montantTotal | prix }}</span>
                <button mat-stroked-button (click)="creer(c)" [disabled]="action()"><mat-icon>add_road</mat-icon>Créer et assigner</button>
              </div>
            }
          </div>
        }
        <div class="carte">
          <fx-table
            [colonnes]="colonnes"
            [donnees]="lignes()"
            [statuts]="['EN_ATTENTE', 'ASSIGNEE', 'EN_COURS', 'LIVREE', 'ANNULEE']"
            [actions]="actions"
            messageVide="Aucune livraison"
          />
        </div>
      }
      <ng-template #actions let-l>
        @if (l.statut === 'ASSIGNEE') {
          <button mat-icon-button (click)="demarrer(l)" [disabled]="action()" matTooltip="Démarrer"><mat-icon>play_arrow</mat-icon></button>
        }
        @if (l.statut === 'EN_COURS') {
          <button mat-icon-button (click)="terminer(l)" [disabled]="action()" matTooltip="Terminer"><mat-icon>done_all</mat-icon></button>
        }
        <a mat-icon-button [routerLink]="['/commandes', l.commandeId]" matTooltip="Commande"><mat-icon>receipt_long</mat-icon></a>
      </ng-template>
    </div>
  `,
  styles: `
    .a-livrer { margin-bottom: 1.25rem; }
    h2 { font-size: 1.1rem; }
    .ligne { display: flex; align-items: center; gap: 1rem; flex-wrap: wrap; padding: 0.5rem 0; border-bottom: 1px solid var(--fx-bordure); }
    .ligne span.texte-gris { flex: 1; }
  `,
})
export class AdminDeliveriesPage {
  private readonly livraisonService = inject(LivraisonService);
  private readonly commandeService = inject(CommandeService);
  private readonly notification = inject(NotificationService);
  private readonly dialog = inject(MatDialog);

  protected readonly colonnes: Colonne[] = [
    { cle: 'id', libelle: 'N°' },
    { cle: 'commandeId', libelle: 'Commande' },
    { cle: 'livreurId', libelle: 'Livreur' },
    { cle: 'vehicule', libelle: 'Véhicule', type: 'enum' },
    { cle: 'dateCreation', libelle: 'Créée le', type: 'date' },
    { cle: 'dateLivraison', libelle: 'Livrée le', type: 'date' },
    { cle: 'statut', libelle: 'Statut', type: 'statut' },
  ];
  protected readonly chargement = signal(true);
  protected readonly action = signal(false);
  private readonly livraisons = signal<LivraisonResponse[]>([]);
  private readonly commandes = signal<CommandeResponse[]>([]);
  protected readonly lignes = computed(() =>
    this.livraisons().map((l) => ({ ...l, livreurId: l.livreur?.id ?? null, vehicule: l.livreur?.typeVehicule ?? null })),
  );
  protected readonly aLivrer = computed(() => {
    const avecLivraison = new Set(this.livraisons().map((l) => l.commandeId));
    return this.commandes().filter((c) => c.statut === 'CONFIRMEE' && !avecLivraison.has(c.id));
  });

  constructor() {
    this.charger();
  }

  protected creer(c: CommandeResponse): void {
    this.executer(this.livraisonService.creerPourCommande(c.id), `Livraison créée pour la commande n° ${c.id}`);
  }

  protected demarrer(l: LivraisonResponse): void {
    this.executer(this.livraisonService.demarrer(l.id), `Livraison n° ${l.id} démarrée`);
  }

  protected terminer(l: LivraisonResponse): void {
    this.dialog
      .open(ConfirmDialog, {
        data: { titre: 'Terminer la livraison', message: `Marquer la livraison n° ${l.id} comme livrée ?`, confirmer: 'Terminer' },
      })
      .afterClosed()
      .subscribe((ok) => ok && this.executer(this.livraisonService.terminer(l.id), `Livraison n° ${l.id} terminée`));
  }

  private executer(appel: Observable<unknown>, succes: string): void {
    this.action.set(true);
    appel.subscribe({
      next: () => {
        this.notification.succes(succes);
        this.action.set(false);
        this.charger();
      },
      error: () => this.action.set(false),
    });
  }

  private charger(): void {
    forkJoin({
      livraisons: this.livraisonService.lister(),
      commandes: this.commandeService.lister().pipe(catchError(() => of([] as CommandeResponse[]))),
    }).subscribe({
      next: ({ livraisons, commandes }) => {
        this.livraisons.set(livraisons);
        this.commandes.set(commandes);
        this.chargement.set(false);
      },
      error: () => this.chargement.set(false),
    });
  }
}
