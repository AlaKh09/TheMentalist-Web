import { Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MatButtonToggleModule } from '@angular/material/button-toggle';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { RestaurantResponse } from '../../models';
import { RestaurantService } from '../../services/restaurant.service';
import { EmptyState } from '../../shared/components/empty-state';
import { Loading } from '../../shared/components/loading';
import { RestaurantCard } from './restaurant-card';

@Component({
  selector: 'fx-restaurant-list',
  imports: [FormsModule, MatFormFieldModule, MatInputModule, MatIconModule, MatButtonToggleModule, RestaurantCard, Loading, EmptyState],
  template: `
    <div class="page">
      <div class="page-titre">
        <div>
          <h1><mat-icon>restaurant</mat-icon>Restaurants</h1>
          <p>Trouvez votre prochain repas</p>
        </div>
      </div>

      <div class="barre">
        <mat-form-field appearance="outline" class="recherche" subscriptSizing="dynamic">
          <mat-label>Rechercher un restaurant</mat-label>
          <mat-icon matPrefix>search</mat-icon>
          <input matInput [ngModel]="recherche()" (ngModelChange)="recherche.set($event)" placeholder="Nom du restaurant" />
        </mat-form-field>
        <mat-button-toggle-group [value]="ouvertsSeulement()" (change)="ouvertsSeulement.set($event.value)">
          <mat-button-toggle [value]="true">Ouverts</mat-button-toggle>
          <mat-button-toggle [value]="false">Tous</mat-button-toggle>
        </mat-button-toggle-group>
      </div>

      @if (chargement()) {
        <fx-chargement />
      } @else if (filtres().length === 0) {
        <fx-vide icone="search_off" message="Aucun restaurant ne correspond à votre recherche" />
      } @else {
        <div class="grille">
          @for (r of filtres(); track r.id) {
            <fx-carte-restaurant [restaurant]="r" />
          }
        </div>
      }
    </div>
  `,
  styles: `
    .barre { display: flex; gap: 1rem; align-items: center; flex-wrap: wrap; margin-bottom: 1.5rem; }
    .recherche { flex: 1; min-width: 240px; }
  `,
})
export class RestaurantListPage {
  private readonly restaurantService = inject(RestaurantService);
  protected readonly chargement = signal(true);
  protected readonly recherche = signal('');
  protected readonly ouvertsSeulement = signal(true);
  private readonly restaurants = signal<RestaurantResponse[]>([]);

  /** Les restaurants en attente de validation ne sont pas proposés au public */
  protected readonly filtres = computed(() => {
    const texte = this.recherche().trim().toLowerCase();
    return this.restaurants()
      .filter((r) => r.statut !== 'EN_ATTENTE_VALIDATION')
      .filter((r) => !this.ouvertsSeulement() || r.statut === 'OUVERT')
      .filter((r) => !texte || r.nom.toLowerCase().includes(texte));
  });

  constructor() {
    this.restaurantService.lister().subscribe({
      next: (liste) => {
        this.restaurants.set(liste);
        this.chargement.set(false);
      },
      error: () => this.chargement.set(false),
    });
  }
}
