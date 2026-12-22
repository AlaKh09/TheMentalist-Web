import { Component, computed, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatIconModule } from '@angular/material/icon';
import { RestaurantResponse } from '../../models';
import { StatusBadge } from '../../shared/components/status-badge';

const ICONES = ['restaurant', 'local_pizza', 'ramen_dining', 'lunch_dining', 'bakery_dining', 'set_meal'];

/** Carte restaurant (accueil, liste) : style des slides, icône blanche dans un cercle rouge */
@Component({
  selector: 'fx-carte-restaurant',
  imports: [RouterLink, MatIconModule, StatusBadge],
  template: `
    <a class="carte-resto" [routerLink]="['/restos', restaurant().id]">
      <div class="visuel">
        <span class="cercle"><mat-icon>{{ icone() }}</mat-icon></span>
      </div>
      <div class="corps">
        <div class="entete">
          <h3>{{ restaurant().nom }}</h3>
          <fx-statut [statut]="restaurant().statut" />
        </div>
        <p class="description">{{ restaurant().description || 'Cuisine maison préparée avec soin.' }}</p>
        <p class="adresse"><mat-icon>place</mat-icon>{{ restaurant().adresse }}</p>
      </div>
    </a>
  `,
  styles: `
    .carte-resto {
      display: block;
      background: var(--fx-carte);
      border: 1px solid var(--fx-bordure);
      border-radius: var(--fx-rayon);
      overflow: hidden;
      text-decoration: none;
      color: inherit;
      transition: transform 0.2s, border-color 0.2s;
      height: 100%;
    }
    .carte-resto:hover { transform: translateY(-4px); border-color: var(--fx-rouge); }
    .visuel {
      height: 120px;
      display: grid;
      place-items: center;
      background: radial-gradient(circle at 50% 120%, rgba(231, 0, 19, 0.35), transparent 70%), var(--fx-carte-2);
      border-bottom: 1px solid var(--fx-bordure);
    }
    .cercle {
      width: 72px;
      height: 72px;
      border-radius: 50%;
      background: var(--fx-rouge);
      display: grid;
      place-items: center;
    }
    .cercle mat-icon { color: #fff; font-size: 38px; width: 38px; height: 38px; }
    .corps { padding: 1rem 1.2rem 1.2rem; }
    .entete { display: flex; justify-content: space-between; align-items: center; gap: 0.5rem; }
    h3 { margin: 0; font-size: 1.1rem; }
    .description {
      color: var(--fx-texte-2);
      font-size: 0.9rem;
      margin: 0.5rem 0;
      display: -webkit-box;
      -webkit-line-clamp: 2;
      -webkit-box-orient: vertical;
      overflow: hidden;
    }
    .adresse { display: flex; align-items: center; gap: 0.2rem; font-size: 0.85rem; color: var(--fx-texte-3); margin: 0; }
    .adresse mat-icon { font-size: 18px; width: 18px; height: 18px; color: var(--fx-rouge-clair); }
  `,
})
export class RestaurantCard {
  readonly restaurant = input.required<RestaurantResponse>();
  protected readonly icone = computed(() => ICONES[this.restaurant().id % ICONES.length]);
}
