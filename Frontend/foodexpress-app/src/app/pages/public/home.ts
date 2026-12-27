import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { AuthService } from '../../core/auth/auth.service';
import { RestaurantResponse } from '../../models';
import { RestaurantService } from '../../services/restaurant.service';
import { EmptyState } from '../../shared/components/empty-state';
import { Loading } from '../../shared/components/loading';
import { RestaurantCard } from './restaurant-card';

@Component({
  selector: 'fx-home',
  imports: [RouterLink, MatButtonModule, MatIconModule, RestaurantCard, Loading, EmptyState],
  template: `
    <section class="banniere">
      <img src="foodexpress-logo.png" alt="Logo FoodExpress" class="sigle" width="180" height="180" />
      <h1 class="logo-texte titre">Food<span>Express</span></h1>
      <p class="slogan">Application de livraison 100 % tunisienne</p>
      <p class="phrase">Des prix proches de ceux du restaurant</p>
      <div class="ligne-actions centre">
        @if (!auth.connecte() || auth.peutAcheter()) {
          <a mat-flat-button routerLink="/restos" class="gros"><mat-icon>restaurant_menu</mat-icon>Commander</a>
        }
        <a mat-stroked-button routerLink="/restos" class="gros">Voir les restaurants</a>
      </div>
      @if (!auth.connecte()) {
        <p class="inscription">
          Client, restaurateur ou livreur ?
          <a href="#" (click)="$event.preventDefault(); auth.inscription()">Créer un compte</a>
        </p>
      }
    </section>

    <section class="page">
      <div class="atouts">
        <div class="carte atout">
          <span class="icone-cercle"><mat-icon>storefront</mat-icon></span>
          <div><strong>Restaurants validés</strong><span>Des partenaires vérifiés par notre équipe</span></div>
        </div>
        <div class="carte atout">
          <span class="icone-cercle"><mat-icon>sell</mat-icon></span>
          <div><strong>Prix justes</strong><span>Des prix proches de ceux du restaurant</span></div>
        </div>
        <div class="carte atout">
          <span class="icone-cercle"><mat-icon>delivery_dining</mat-icon></span>
          <div><strong>Suivi en direct</strong><span>De la cuisine jusqu'à votre porte</span></div>
        </div>
      </div>

      <div class="page-titre">
        <div>
          <h1><mat-icon>local_fire_department</mat-icon>Restaurants ouverts</h1>
          <p>Prêts à préparer votre commande</p>
        </div>
        <a mat-button routerLink="/restos">Tout voir <mat-icon iconPositionEnd>arrow_forward</mat-icon></a>
      </div>

      @if (chargement()) {
        <fx-chargement />
      } @else if (vedettes().length === 0) {
        <fx-vide icone="storefront" message="Aucun restaurant ouvert pour le moment" />
      } @else {
        <div class="grille">
          @for (r of vedettes(); track r.id) {
            <fx-carte-restaurant [restaurant]="r" />
          }
        </div>
      }
    </section>
  `,
  styles: `
    .inscription { margin: 1.2rem 0 0; color: var(--fx-texte-3); }
    .inscription a { color: var(--fx-rouge); font-weight: 600; margin-left: 0.3rem; }
    .inscription a:hover { color: var(--fx-rose); }
    .banniere {
      text-align: center;
      padding: 4rem 1.5rem 5rem;
      background: radial-gradient(ellipse at 50% 0%, rgba(231, 0, 19, 0.28), transparent 65%), var(--fx-fond);
      border-bottom: 1px solid var(--fx-bordure);
    }
    .sigle {
      width: 180px;
      height: 180px;
      border-radius: 50%;
      box-shadow: 0 0 60px rgba(231, 0, 19, 0.45);
    }
    .titre { font-size: clamp(2.6rem, 7vw, 4.2rem); margin: 1.2rem 0 0.4rem; }
    .slogan { font-size: clamp(1.05rem, 2.5vw, 1.35rem); color: var(--fx-texte-3); margin: 0; font-weight: 500; }
    .phrase {
      display: inline-block;
      margin: 1rem 0 2rem;
      padding: 0.35rem 1rem;
      border-radius: 999px;
      border: 1px solid rgba(255, 77, 94, 0.5);
      background: rgba(231, 0, 19, 0.12);
      color: var(--fx-rose);
      font-size: 0.95rem;
    }
    .centre { justify-content: center; }
    .gros { height: 48px; padding: 0 1.6rem; }
    .atouts {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(240px, 1fr));
      gap: 1rem;
      margin: -3.5rem 0 2.5rem;
    }
    .atout { display: flex; align-items: center; gap: 1rem; padding: 1.2rem; }
    .atout div { display: flex; flex-direction: column; }
    .atout span:not(.icone-cercle) { color: var(--fx-texte-2); font-size: 0.85rem; }
  `,
})
export class HomePage {
  protected readonly auth = inject(AuthService);
  private readonly restaurantService = inject(RestaurantService);
  protected readonly chargement = signal(true);
  private readonly restaurants = signal<RestaurantResponse[]>([]);
  protected readonly vedettes = computed(() => this.restaurants().filter((r) => r.statut === 'OUVERT').slice(0, 6));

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
