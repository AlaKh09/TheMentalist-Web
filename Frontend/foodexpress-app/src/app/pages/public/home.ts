import { DemandesCompteService } from '../../core/demandes-compte.service';
import { LivraisonResponse } from '../../models';
import { LivraisonService } from '../../services/livraison.service';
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
    @if (!auth.connecte() || auth.peutAcheter()) {
      <div class="plats" aria-hidden="true">
        @for (plat of ['🍔', '🍝', '🥗', '🍲', '🍴']; track plat; let i = $index) {
          <span [style.animation-delay.s]="i * 4">{{ plat }}</span>
        }
      </div>
    }
    @if (auth.estLivreur()) {
      <div class="route" aria-hidden="true">
        <div class="chaussee"></div>
        <svg class="moto" viewBox="0 0 200 120">
          <g class="roue" style="transform-origin: 45px 90px"><circle cx="45" cy="90" r="24" /><path d="M45 68v44M23 90h44" /></g>
          <g class="roue" style="transform-origin: 155px 90px"><circle cx="155" cy="90" r="24" /><path d="M155 68v44M133 90h44" /></g>
          <path class="cadre" d="M45 90 L80 62 H128 L155 90 M128 62 L140 38 h14 M80 62 L100 90 H130" />
          <path class="pilote" d="M92 58 L104 30 L134 42 M92 58 L118 66 L112 86" />
          <circle class="casque" cx="108" cy="17" r="12" />
          <rect class="caisse" x="42" y="32" width="36" height="28" rx="4" />
        </svg>
      </div>
    }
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
      @if (livraisonEnCours(); as liv) {
        <a class="carte en-cours" [routerLink]="['/commandes', liv.commandeId]">
          <mat-icon>delivery_dining</mat-icon>
          <h2>Commande en cours n° {{ liv.commandeId }}</h2>
          <p>{{ liv.statut === 'EN_COURS' ? 'En route : touchez pour finaliser' : 'Assignée : touchez pour démarrer' }}</p>
        </a>
      }

      @if (auth.estAdmin()) {
        <div class="carte" style="margin-bottom: 1.5rem">
          <h2><mat-icon>notifications</mat-icon> Notifications</h2>
          @for (d of demandes.demandes(); track d.iduser) {
            <p>Nouveau compte à valider : <strong>{{ d.prenom }} {{ d.nom }}</strong> ({{ d.roleDemande }})
              <a mat-button routerLink="/admin/utilisateurs" [queryParams]="{ onglet: 'demandes' }">Traiter</a></p>
          }
          @for (r of restaurantsEnAttente(); track r.id) {
            <p>Restaurant à valider : <strong>{{ r.nom }}</strong>
              <a mat-button routerLink="/admin/restaurants">Traiter</a></p>
          }
          @if (!demandes.demandes().length && !restaurantsEnAttente().length) {
            <p class="texte-gris">Aucune demande en attente</p>
          }
        </div>
      }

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
    .plats { position: fixed; inset: 0; overflow: hidden; pointer-events: none; z-index: 0; perspective: 700px; }
    .plats span { position: absolute; left: -12rem; bottom: 6vh; font-size: 7rem; line-height: 1.2; opacity: 0.35; will-change: transform;
      filter: drop-shadow(10px 16px 8px rgba(0, 0, 0, 0.6)); animation: plat 20s linear infinite backwards; }
    .plats span:nth-child(even) { bottom: 38vh; }
    @keyframes plat {
      0% { transform: translate3d(0, 0, -200px) rotateY(0deg); }
      50% { transform: translate3d(60vw, -30px, 80px) rotateY(180deg); }
      100% { transform: translate3d(calc(100vw + 24rem), 0, -200px) rotateY(360deg); }
    }
    @media (prefers-reduced-motion: reduce) { .plats { display: none; } }
    .route { position: fixed; inset: auto 0 0 0; height: 40vh; overflow: hidden; pointer-events: none; opacity: 0.3; z-index: 0; perspective: 300px; }
    .chaussee { position: absolute; inset: 0 -50% 0; transform: rotateX(60deg); transform-origin: bottom;
      background: repeating-linear-gradient(90deg, #fff 0 60px, transparent 60px 120px) 0 50% / 100% 8px no-repeat, #333;
      animation: defile 0.6s linear infinite; }
    .moto { position: absolute; bottom: 18%; width: 260px; fill: none; stroke: var(--fx-rouge); stroke-width: 6; stroke-linecap: round;
      filter: drop-shadow(8px 10px 4px rgba(0, 0, 0, 0.6)); animation: roule 9s linear infinite; }
    .roue { animation: tourne 0.6s linear infinite; }
    .caisse, .casque { fill: var(--fx-rouge); }
    @keyframes defile { to { background-position: -120px 50%; } }
    @keyframes tourne { to { transform: rotate(360deg); } }
    @keyframes roule { from { left: -280px; } to { left: 100%; } }
    @media (prefers-reduced-motion: reduce) { .moto, .roue, .chaussee { animation: none; } .moto { left: 40%; } }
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
    .en-cours { display: block; text-align: center; padding: 2.5rem; margin: 0 auto 1.5rem; max-width: 34rem; text-decoration: none; color: inherit; border: 2px solid var(--fx-rouge); }
    .en-cours mat-icon { font-size: 3rem; width: 3rem; height: 3rem; }
  `,
})
export class HomePage {
  protected readonly auth = inject(AuthService);
  private readonly restaurantService = inject(RestaurantService);
  protected readonly chargement = signal(true);
  private readonly restaurants = signal<RestaurantResponse[]>([]);
  protected readonly vedettes = computed(() => this.restaurants().filter((r) => r.statut === 'OUVERT').slice(0, 6));

  protected readonly demandes = inject(DemandesCompteService);
  protected readonly restaurantsEnAttente = computed(() =>
    this.restaurants().filter((r) => r.statut === 'EN_ATTENTE_VALIDATION'),
  );
  protected readonly livraisonEnCours = signal<LivraisonResponse | null>(null);

  constructor() {
    if (this.auth.estAdmin()) {
      void this.demandes.rafraichir();
    } else if (this.auth.estLivreur()) {
      inject(LivraisonService)
        .lister()
        .subscribe((l) => this.livraisonEnCours.set(l.find((x) => x.statut === 'ASSIGNEE' || x.statut === 'EN_COURS') ?? null));
    }
    this.restaurantService.lister().subscribe({
      next: (liste) => {
        this.restaurants.set(liste);
        this.chargement.set(false);
      },
      error: () => this.chargement.set(false),
    });
  }
}
