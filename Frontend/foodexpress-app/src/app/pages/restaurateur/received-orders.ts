import { MotifDialog } from '../../shared/components/motif-dialog';
import { MatDialog } from '@angular/material/dialog';
import { UserService } from '../../services/user.service';
import { ConfirmDialog } from '../../shared/components/confirm-dialog';
import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatMenuModule } from '@angular/material/menu';
import { MatTooltipModule } from '@angular/material/tooltip';
import { catchError, forkJoin, of } from 'rxjs';
import { AuthService } from '../../core/auth/auth.service';
import { NotificationService } from '../../core/notification.service';
import { CommandeResponse, LivraisonResponse, RestaurantResponse, STATUTS_COMMANDE, StatutCommande, transitionsPossibles } from '../../models';
import { CommandeService } from '../../services/commande.service';
import { LivraisonService } from '../../services/livraison.service';
import { RestaurantService } from '../../services/restaurant.service';
import { Colonne, DataTable } from '../../shared/components/data-table';
import { EmptyState } from '../../shared/components/empty-state';
import { Loading } from '../../shared/components/loading';
import { StatusBadge } from '../../shared/components/status-badge';

interface LigneCommande extends CommandeResponse {
  restaurant: string;
  articles: number;
  livraison: string;
}

@Component({
  selector: 'fx-received-orders',
  imports: [RouterLink, MatButtonModule, MatIconModule, MatMenuModule, MatTooltipModule, DataTable, Loading, EmptyState, StatusBadge],
  template: `
    <div class="page">
      <div class="page-titre">
        <div>
          <h1><mat-icon>inbox</mat-icon>Commandes reçues</h1>
          <p>Commandes passées dans vos restaurants</p>
        </div>
        <button mat-stroked-button (click)="charger()"><mat-icon>refresh</mat-icon>Actualiser</button>
      </div>

      @if (chargement()) {
        <fx-chargement />
      } @else if (restaurants().length === 0) {
        <fx-vide icone="add_business" message="Vous n'avez pas encore de restaurant" />
      } @else {
        <div class="compteurs">
          @for (s of statuts; track s) {
            <div class="compteur carte"><fx-statut [statut]="s" /><strong>{{ compteurs()[s] }}</strong></div>
          }
        </div>
        <div class="carte">
          <fx-table
            [colonnes]="colonnes"
            [donnees]="lignes()"
            [statuts]="statuts"
            [actions]="actions"
            messageVide="Aucune commande pour le moment"
          />
        </div>
      }

      <ng-template #actions let-c>
        @if (c.statut !== 'LIVREE' && c.statut !== 'ANNULEE') {
          <button mat-icon-button (click)="annuler(c)" matTooltip="Annuler la commande"><mat-icon>cancel</mat-icon></button>
        }
        <button mat-icon-button (click)="voirClient(c)" matTooltip="Client"><mat-icon>person</mat-icon></button>
        <a mat-icon-button [routerLink]="['/commandes', c.id]" matTooltip="Détail"><mat-icon>visibility</mat-icon></a>
        @if (transitionsDe(c.statut).length) {
          <button mat-icon-button [matMenuTriggerFor]="menu" matTooltip="Changer le statut"><mat-icon>sync_alt</mat-icon></button>
          <mat-menu #menu="matMenu">
            @for (s of transitionsDe(c.statut); track s) {
              <button mat-menu-item (click)="changerStatut(c, s)"><fx-statut [statut]="s" /></button>
            }
          </mat-menu>
        }
      </ng-template>
    </div>
  `,
  styles: `
    .compteurs { display: grid; grid-template-columns: repeat(auto-fit, minmax(150px, 1fr)); gap: 0.8rem; margin-bottom: 1.25rem; }
    .compteur { display: flex; justify-content: space-between; align-items: center; padding: 0.9rem 1rem; }
    .compteur strong { font-size: 1.4rem; }
  `,
})
export class ReceivedOrdersPage {
  private readonly auth = inject(AuthService);
  private readonly userService = inject(UserService);
  private readonly dialog = inject(MatDialog);

  protected annuler(c: CommandeResponse): void {
    this.dialog
      .open(MotifDialog, { data: { titre: `Annuler la commande n° ${c.id}`, confirmer: 'Annuler la commande' } })
      .afterClosed()
      .subscribe((motif?: string) => {
        if (!motif) return;
        this.commandeService.annuler(c.id, motif).subscribe(() => location.reload());
      });
  }

  protected voirClient(c: CommandeResponse): void {
    this.userService.nomClient(c.clientId).subscribe((client) =>
      this.dialog.open(ConfirmDialog, {
        data: { titre: client.nom || 'Client', message: `Adresse de livraison : ${c.adresseLivraison}`, confirmer: 'Fermer' },
      }),
    );
  }
  private readonly restaurantService = inject(RestaurantService);
  private readonly commandeService = inject(CommandeService);
  private readonly livraisonService = inject(LivraisonService);
  private readonly notification = inject(NotificationService);

  protected readonly statuts = STATUTS_COMMANDE;
  protected readonly colonnes: Colonne[] = [
    { cle: 'id', libelle: 'N°' },
    { cle: 'restaurant', libelle: 'Restaurant' },
    { cle: 'dateCreation', libelle: 'Date', type: 'date' },
    { cle: 'articles', libelle: 'Articles' },
    { cle: 'montantTotal', libelle: 'Montant', type: 'prix' },
    { cle: 'modePaiement', libelle: 'Paiement', type: 'enum' },
    { cle: 'statut', libelle: 'Statut', type: 'statut' },
    { cle: 'livraison', libelle: 'Livraison', type: 'enum' },
  ];

  protected readonly chargement = signal(true);
  protected readonly restaurants = signal<RestaurantResponse[]>([]);
  private readonly commandes = signal<CommandeResponse[]>([]);
  private readonly livraisons = signal<LivraisonResponse[]>([]);

  protected readonly lignes = computed<LigneCommande[]>(() => {
    const noms = new Map(this.restaurants().map((r) => [r.id, r.nom]));
    const livraisons = new Map(this.livraisons().map((l) => [l.commandeId, l.statut as string]));
    return this.commandes()
      .map((c) => ({
        ...c,
        restaurant: noms.get(c.restaurantId) ?? String(c.restaurantId),
        articles: c.lignes.reduce((n, l) => n + l.quantite, 0),
        livraison: livraisons.get(c.id) ?? '—',
      }))
      .sort((a, b) => b.dateCreation.localeCompare(a.dateCreation));
  });

  protected readonly compteurs = computed(() => {
    const res = Object.fromEntries(STATUTS_COMMANDE.map((s) => [s, 0])) as Record<StatutCommande, number>;
    this.commandes().forEach((c) => res[c.statut]++);
    return res;
  });

  constructor() {
    this.charger();
  }

  protected transitionsDe(statut: StatutCommande): StatutCommande[] {
    return transitionsPossibles(statut).filter((s) => s !== 'ANNULEE');
  }

  protected charger(): void {
    const appel = this.auth.estAdmin() ? this.restaurantService.lister() : this.restaurantService.mesRestaurants();
    appel.subscribe({
      next: (restaurants) => {
        this.restaurants.set(restaurants);
        if (restaurants.length === 0) {
          this.chargement.set(false);
          return;
        }
        forkJoin({
          commandes: forkJoin(restaurants.map((r) => this.commandeService.lister({ restaurantId: r.id }))),
          livraisons: this.auth.estAdmin()
            ? this.livraisonService.lister().pipe(catchError(() => of([] as LivraisonResponse[])))
            : of([] as LivraisonResponse[]),
        }).subscribe({
          next: ({ commandes, livraisons }) => {
            this.commandes.set(commandes.flat());
            this.livraisons.set(livraisons);
            this.chargement.set(false);
          },
          error: () => this.chargement.set(false),
        });
      },
      error: () => this.chargement.set(false),
    });
  }

  protected changerStatut(c: CommandeResponse, statut: StatutCommande): void {
    this.commandeService.changerStatut(c.id, statut).subscribe(() => {
      this.notification.succes(`Commande n° ${c.id} mise à jour`);
      this.charger();
    });
  }

  protected creerLivraison(c: CommandeResponse): void {
    this.livraisonService.creerPourCommande(c.id).subscribe((l) => {
      this.notification.succes(`Livraison n° ${l.id} créée${l.livreur ? ` (livreur n° ${l.livreur.id})` : ''}`);
      this.charger();
    });
  }
}
