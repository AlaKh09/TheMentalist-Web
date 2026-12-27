import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatIconModule } from '@angular/material/icon';
import { MatTooltipModule } from '@angular/material/tooltip';
import { catchError, forkJoin, of } from 'rxjs';
import { NotificationService } from '../../core/notification.service';
import { CommandeResponse, RestaurantResponse, STATUTS_COMMANDE } from '../../models';
import { CommandeService } from '../../services/commande.service';
import { RestaurantService } from '../../services/restaurant.service';
import { MotifDialog } from '../../shared/components/motif-dialog';
import { Colonne, DataTable } from '../../shared/components/data-table';
import { Loading } from '../../shared/components/loading';

@Component({
  selector: 'fx-admin-orders',
  imports: [RouterLink, MatButtonModule, MatIconModule, MatTooltipModule, DataTable, Loading],
  template: `
    <div class="page">
      <div class="page-titre">
        <div>
          <h1><mat-icon>receipt_long</mat-icon>Toutes les commandes</h1>
          <p>{{ lignes().length }} commande(s)</p>
        </div>
        <a mat-flat-button routerLink="/admin/commandes/nouvelle"><mat-icon>add</mat-icon>Nouvelle commande</a>
      </div>
      @if (chargement()) {
        <fx-chargement />
      } @else {
        <div class="carte">
          <fx-table [colonnes]="colonnes" [donnees]="lignes()" [statuts]="statuts" [actions]="actions" messageVide="Aucune commande" />
        </div>
      }
      <ng-template #actions let-c>
        <a mat-icon-button [routerLink]="['/commandes', c.id]" matTooltip="Détail et actions"><mat-icon>visibility</mat-icon></a>
        @if (c.statut === 'CREEE' || c.statut === 'CONFIRMEE') {
          <button mat-icon-button (click)="annuler(c)" matTooltip="Annuler"><mat-icon>cancel</mat-icon></button>
        }
      </ng-template>
    </div>
  `,
})
export class AdminOrdersPage {
  private readonly commandeService = inject(CommandeService);
  private readonly restaurantService = inject(RestaurantService);
  private readonly notification = inject(NotificationService);
  private readonly dialog = inject(MatDialog);

  protected readonly statuts = STATUTS_COMMANDE;
  protected readonly colonnes: Colonne[] = [
    { cle: 'id', libelle: 'N°' },
    { cle: 'clientId', libelle: 'Client' },
    { cle: 'restaurant', libelle: 'Restaurant' },
    { cle: 'dateCreation', libelle: 'Date', type: 'date' },
    { cle: 'montantTotal', libelle: 'Montant', type: 'prix' },
    { cle: 'modePaiement', libelle: 'Paiement', type: 'enum' },
    { cle: 'statut', libelle: 'Statut', type: 'statut' },
  ];
  protected readonly chargement = signal(true);
  private readonly commandes = signal<CommandeResponse[]>([]);
  private readonly restaurants = signal<RestaurantResponse[]>([]);
  protected readonly lignes = computed(() => {
    const noms = new Map(this.restaurants().map((r) => [r.id, r.nom]));
    return this.commandes().map((c) => ({ ...c, restaurant: noms.get(c.restaurantId) ?? String(c.restaurantId) }));
  });

  constructor() {
    forkJoin({
      commandes: this.commandeService.lister(),
      restaurants: this.restaurantService.lister().pipe(catchError(() => of([] as RestaurantResponse[]))),
    }).subscribe({
      next: ({ commandes, restaurants }) => {
        this.commandes.set(commandes);
        this.restaurants.set(restaurants);
        this.chargement.set(false);
      },
      error: () => this.chargement.set(false),
    });
  }

  protected annuler(c: CommandeResponse): void {
    this.dialog
      .open(MotifDialog, { data: { titre: `Annuler la commande n° ${c.id}`, confirmer: 'Annuler la commande' } })
      .afterClosed()
      .subscribe((motif?: string) => {
        if (!motif) return;
        this.commandeService.annuler(c.id, motif).subscribe(() => {
          this.commandes.update((liste) => liste.map((x) => (x.id === c.id ? { ...x, statut: 'ANNULEE' as const } : x)));
          this.notification.succes(`Commande n° ${c.id} annulée`);
        });
      });
  }
}
