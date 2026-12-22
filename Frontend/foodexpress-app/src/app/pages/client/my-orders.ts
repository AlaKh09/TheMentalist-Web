import { DatePipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatChipsModule } from '@angular/material/chips';
import { MatIconModule } from '@angular/material/icon';
import { forkJoin, of, catchError } from 'rxjs';
import { CommandeResponse, STATUTS_COMMANDE, StatutCommande } from '../../models';
import { CommandeService } from '../../services/commande.service';
import { RestaurantService } from '../../services/restaurant.service';
import { EmptyState } from '../../shared/components/empty-state';
import { Loading } from '../../shared/components/loading';
import { StatusBadge } from '../../shared/components/status-badge';
import { LibellePipe } from '../../shared/pipes/libelle.pipe';
import { PrixPipe } from '../../shared/pipes/prix.pipe';

@Component({
  selector: 'fx-my-orders',
  imports: [RouterLink, DatePipe, MatButtonModule, MatIconModule, MatChipsModule, Loading, EmptyState, StatusBadge, PrixPipe, LibellePipe],
  template: `
    <div class="page">
      <div class="page-titre">
        <div>
          <h1><mat-icon>receipt_long</mat-icon>Mes commandes</h1>
          <p>Suivez vos commandes en cours et passées</p>
        </div>
        <a mat-flat-button routerLink="/restos"><mat-icon>add</mat-icon>Nouvelle commande</a>
      </div>

      @if (chargement()) {
        <fx-chargement />
      } @else if (commandes().length === 0) {
        <fx-vide icone="receipt_long" message="Aucune commande pour le moment">
          <a mat-flat-button routerLink="/restos">Commander maintenant</a>
        </fx-vide>
      } @else {
        <mat-chip-listbox class="filtres" [value]="filtre()" (change)="filtre.set($event.value ?? '')">
          <mat-chip-option value="">Toutes</mat-chip-option>
          @for (s of statuts; track s) {
            <mat-chip-option [value]="s">{{ s | libelle }}</mat-chip-option>
          }
        </mat-chip-listbox>

        <div class="liste">
          @for (c of affichees(); track c.id) {
            <a class="commande carte" [routerLink]="['/commandes', c.id]">
              <div class="gauche">
                <strong>Commande n° {{ c.id }}</strong>
                <span>{{ nomsRestaurants()[c.restaurantId] ?? 'Restaurant ' + c.restaurantId }}</span>
                <small class="texte-gris">{{ c.dateCreation | date: 'dd/MM/yyyy à HH:mm' }} · {{ c.lignes.length }} article(s)</small>
              </div>
              <div class="droite">
                <fx-statut [statut]="c.statut" />
                <span class="prix">{{ c.montantTotal | prix }}</span>
              </div>
              <mat-icon class="fleche">chevron_right</mat-icon>
            </a>
          } @empty {
            <fx-vide icone="filter_alt_off" message="Aucune commande avec ce statut" />
          }
        </div>
      }
    </div>
  `,
  styles: `
    .filtres { margin-bottom: 1rem; display: block; }
    .liste { display: flex; flex-direction: column; gap: 0.8rem; }
    .commande {
      display: flex;
      align-items: center;
      gap: 1rem;
      text-decoration: none;
      color: inherit;
      padding: 1rem 1.25rem;
      transition: transform 0.15s;
    }
    .commande:hover { transform: translateX(4px); }
    .gauche { flex: 1; display: flex; flex-direction: column; gap: 0.15rem; }
    .droite { display: flex; flex-direction: column; align-items: flex-end; gap: 0.3rem; }
    .fleche { color: var(--fx-texte-2); }
  `,
})
export class MyOrdersPage {
  private readonly commandeService = inject(CommandeService);
  private readonly restaurantService = inject(RestaurantService);

  protected readonly statuts = STATUTS_COMMANDE;
  protected readonly chargement = signal(true);
  protected readonly commandes = signal<CommandeResponse[]>([]);
  protected readonly nomsRestaurants = signal<Record<number, string>>({});
  protected readonly filtre = signal<StatutCommande | ''>('');
  protected readonly affichees = computed(() => {
    const f = this.filtre();
    return [...this.commandes()]
      .filter((c) => !f || c.statut === f)
      .sort((a, b) => b.dateCreation.localeCompare(a.dateCreation));
  });

  constructor() {
    // Le backend ne renvoie que les commandes du client connecté
    forkJoin({
      commandes: this.commandeService.lister(),
      restaurants: this.restaurantService.lister().pipe(catchError(() => of([]))),
    }).subscribe({
      next: ({ commandes, restaurants }) => {
        this.commandes.set(commandes);
        this.nomsRestaurants.set(Object.fromEntries(restaurants.map((r) => [r.id, r.nom])));
        this.chargement.set(false);
      },
      error: () => this.chargement.set(false),
    });
  }
}
