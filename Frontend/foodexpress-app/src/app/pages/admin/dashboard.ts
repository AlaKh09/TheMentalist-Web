import { AideService } from '../../services/aide.service';
import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatIconModule } from '@angular/material/icon';
import { GROUPES_ADMIN } from '../../core/navigation';
import { Observable, catchError, forkJoin, of } from 'rxjs';
import { CommandeResponse, LivraisonResponse, Paiement, RestaurantResponse, STATUTS_COMMANDE, StatutCommande, UserResponse } from '../../models';
import { CommandeService } from '../../services/commande.service';
import { LivraisonService } from '../../services/livraison.service';
import { PaiementService } from '../../services/paiement.service';
import { RestaurantService } from '../../services/restaurant.service';
import { UserService } from '../../services/user.service';
import { Loading } from '../../shared/components/loading';
import { StatusBadge } from '../../shared/components/status-badge';
import { PrixPipe } from '../../shared/pipes/prix.pipe';

/** Si un service ne répond pas, le tableau de bord affiche quand même le reste */
function ouVide<T>(obs: Observable<T[]>): Observable<T[] | null> {
  return obs.pipe(catchError(() => of(null)));
}

@Component({
  selector: 'fx-dashboard',
  imports: [RouterLink, MatIconModule, Loading, StatusBadge, PrixPipe],
  template: `
    <div class="page">
      <div class="page-titre">
        <div>
          <h1><mat-icon>dashboard</mat-icon>Tableau de bord</h1>
          <p>Vue d'ensemble de FoodExpress</p>
        </div>
      </div>

      <nav class="raccourcis">
        @for (g of groupes; track g.libelle) {
          @for (l of g.liens; track l.chemin) {
            <a class="carte raccourci" [routerLink]="l.chemin">
              <span class="icone-cercle"><mat-icon>{{ l.icone }}</mat-icon></span>
              <span><strong>{{ l.libelle }}</strong><small>{{ g.libelle }}</small></span>
            </a>
          }
        }
        <a class="carte raccourci" routerLink="/admin/commandes/nouvelle">
          <span class="icone-cercle"><mat-icon>add_shopping_cart</mat-icon></span>
          <span><strong>Nouvelle commande</strong><small>Commandes</small></span>
        </a>
      </nav>

      @if (chargement()) {
        <fx-chargement />
      } @else {
        <div class="stats">
          <a class="carte stat orange" routerLink="/admin/commandes">
            <mat-icon>receipt_long</mat-icon>
            <div><span>Commandes</span><strong>{{ commandes()?.length ?? '—' }}</strong></div>
          </a>
          <a class="carte stat vert" routerLink="/admin/revenus">
            <mat-icon>payments</mat-icon>
            <div><span>Rentrées totales</span><strong>{{ chiffreAffaires() | prix }}</strong></div>
          </a>
          <a class="carte stat vert" routerLink="/admin/compensations">
            <mat-icon>redeem</mat-icon>
            <div><span>Compensations sortantes</span><strong>{{ totalCompensations() | prix }}</strong></div>
          </a>
          <a class="carte stat vert" routerLink="/admin/gains">
            <mat-icon>savings</mat-icon>
            <div><span>EXPRESS FOOD GAINS</span><strong>{{ chiffreAffaires() * 0.25 - totalCompensations() | prix }}</strong></div>
          </a>
          <div class="carte stat bleu">
            <mat-icon>trending_up</mat-icon>
            <div><span>Montant commandé (hors annulées)</span><strong>{{ montantCommande() | prix }}</strong></div>
          </div>
          <div class="carte stat violet">
            <mat-icon>shopping_basket</mat-icon>
            <div><span>Panier moyen</span><strong>{{ panierMoyen() | prix }}</strong></div>
          </div>
        </div>

        <div class="disposition">
          <section class="carte">
            <h2>Commandes par statut</h2>
            @for (s of statuts; track s) {
              <div class="barre-ligne">
                <fx-statut [statut]="s" />
                <div class="barre"><div class="remplissage" [class]="'remplissage r-' + s" [style.width.%]="pourcentage(s)"></div></div>
                <strong>{{ parStatut()[s] }}</strong>
              </div>
            }
            @if (commandes() === null) {
              <p class="indispo">commande-service indisponible</p>
            }
          </section>

          <section class="carte">
            <h2>Plateforme</h2>
            <a class="ligne-stat" routerLink="/admin/utilisateurs">
              <mat-icon>group</mat-icon><span>Utilisateurs</span><strong>{{ utilisateurs()?.length ?? '—' }}</strong>
            </a>
            <a class="ligne-stat" routerLink="/admin/utilisateurs">
              <mat-icon>block</mat-icon><span>Utilisateurs bloqués</span><strong>{{ bloques() }}</strong>
            </a>
            <a class="ligne-stat" routerLink="/admin/restaurants">
              <mat-icon>storefront</mat-icon><span>Restaurants</span><strong>{{ restaurants()?.length ?? '—' }}</strong>
            </a>
            <a class="ligne-stat attention" routerLink="/admin/restaurants">
              <mat-icon>hourglass_top</mat-icon><span>Restaurants à valider</span><strong>{{ aValider() }}</strong>
            </a>
            <a class="ligne-stat" routerLink="/admin/paiements">
              <mat-icon>payments</mat-icon><span>Paiements</span><strong>{{ paiements()?.length ?? '—' }}</strong>
            </a>
            <a class="ligne-stat" routerLink="/admin/livraisons">
              <mat-icon>local_shipping</mat-icon><span>Livraisons en cours</span><strong>{{ livraisonsEnCours() }}</strong>
            </a>
          </section>
        </div>
      }
    </div>
  `,
  styles: `
    .raccourcis { display: grid; grid-template-columns: repeat(auto-fill, minmax(200px, 1fr)); gap: 0.8rem; margin-bottom: 1.5rem; }
    .raccourci { display: flex; align-items: center; gap: 0.8rem; padding: 0.9rem 1rem; text-decoration: none; color: inherit; transition: border-color 0.2s; }
    .raccourci:hover { border-color: var(--fx-rouge); }
    .raccourci > span:last-child { display: flex; flex-direction: column; }
    .raccourci small { color: var(--fx-texte-2); font-size: 0.75rem; }
    .stats { display: grid; grid-template-columns: repeat(auto-fit, minmax(230px, 1fr)); gap: 1rem; margin-bottom: 1.25rem; }
    .stat { display: flex; align-items: center; gap: 1rem; text-decoration: none; color: inherit; }
    .stat > mat-icon { font-size: 30px; width: 52px; height: 52px; border-radius: 14px; display: grid; place-items: center; color: #fff; }
    .stat div { display: flex; flex-direction: column; }
    .stat span { color: var(--fx-texte-2); font-size: 0.85rem; }
    .stat strong { font-size: 1.45rem; }
    .orange > mat-icon { background: var(--fx-rouge); }
    .vert > mat-icon { background: #15803d; }
    .bleu > mat-icon { background: #1d4ed8; }
    .violet > mat-icon { background: #6d28d9; }
    .disposition { display: grid; grid-template-columns: 1.4fr 1fr; gap: 1.25rem; align-items: start; }
    @media (max-width: 900px) { .disposition { grid-template-columns: 1fr; } }
    h2 { font-size: 1.1rem; }
    .barre-ligne { display: grid; grid-template-columns: 120px 1fr 40px; align-items: center; gap: 0.8rem; margin: 0.7rem 0; }
    .barre-ligne strong { text-align: right; }
    .barre { background: var(--fx-bordure); border-radius: 999px; height: 12px; overflow: hidden; }
    .remplissage { height: 100%; border-radius: 999px; transition: width 0.4s; }
    .r-CREEE { background: #a3a3a3; }
    .r-CONFIRMEE { background: #60a5fa; }
    .r-EN_LIVRAISON { background: #fb923c; }
    .r-LIVREE { background: #4ade80; }
    .r-ANNULEE { background: var(--fx-rouge); }
    .ligne-stat {
      display: flex;
      align-items: center;
      gap: 0.7rem;
      padding: 0.7rem 0.4rem;
      border-bottom: 1px solid var(--fx-bordure);
      text-decoration: none;
      color: inherit;
      border-radius: 8px;
    }
    .ligne-stat:hover { background: var(--fx-carte-2); }
    .ligne-stat mat-icon { color: var(--fx-rouge); }
    .ligne-stat span { flex: 1; }
    .attention mat-icon, .attention strong { color: var(--fx-rouge-clair); }
    .indispo { color: var(--fx-rouge-clair); font-size: 0.85rem; }
  `,
})
export class DashboardPage {
  protected readonly totalCompensations = signal(0);
  private readonly chargementCompensations = inject(AideService)
    .compensations()
    .subscribe((l) => this.totalCompensations.set(l.reduce((t, c) => t + c.montant, 0)));
  private readonly commandeService = inject(CommandeService);
  private readonly userService = inject(UserService);
  private readonly restaurantService = inject(RestaurantService);
  private readonly paiementService = inject(PaiementService);
  private readonly livraisonService = inject(LivraisonService);

  protected readonly statuts = STATUTS_COMMANDE;
  protected readonly groupes = GROUPES_ADMIN;
  protected readonly chargement = signal(true);
  protected readonly commandes = signal<CommandeResponse[] | null>(null);
  protected readonly utilisateurs = signal<UserResponse[] | null>(null);
  protected readonly restaurants = signal<RestaurantResponse[] | null>(null);
  protected readonly paiements = signal<Paiement[] | null>(null);
  protected readonly livraisons = signal<LivraisonResponse[] | null>(null);

  // Statistiques calculées côté front à partir des listes
  protected readonly parStatut = computed(() => {
    const res = Object.fromEntries(STATUTS_COMMANDE.map((s) => [s, 0])) as Record<StatutCommande, number>;
    (this.commandes() ?? []).forEach((c) => res[c.statut]++);
    return res;
  });
  protected readonly chiffreAffaires = computed(() =>
    (this.commandes() ?? []).filter((c) => c.statut === 'LIVREE').reduce((t, c) => t + (c.montantTotal ?? 0), 0),
  );
  private readonly nonAnnulees = computed(() => (this.commandes() ?? []).filter((c) => c.statut !== 'ANNULEE'));
  protected readonly montantCommande = computed(() => this.nonAnnulees().reduce((t, c) => t + (c.montantTotal ?? 0), 0));
  protected readonly panierMoyen = computed(() => (this.nonAnnulees().length ? this.montantCommande() / this.nonAnnulees().length : 0));
  protected readonly bloques = computed(() => (this.utilisateurs() ?? []).filter((u) => u.statut === 'BLOQUE').length);
  protected readonly aValider = computed(() => (this.restaurants() ?? []).filter((r) => r.statut === 'EN_ATTENTE_VALIDATION').length);
  protected readonly livraisonsEnCours = computed(
    () => (this.livraisons() ?? []).filter((l) => l.statut === 'ASSIGNEE' || l.statut === 'EN_COURS').length,
  );

  constructor() {
    forkJoin({
      commandes: ouVide(this.commandeService.lister()),
      utilisateurs: ouVide(this.userService.lister()),
      restaurants: ouVide(this.restaurantService.lister()),
      paiements: ouVide(this.paiementService.lister()),
      livraisons: ouVide(this.livraisonService.lister()),
    }).subscribe((r) => {
      this.commandes.set(r.commandes);
      this.utilisateurs.set(r.utilisateurs);
      this.restaurants.set(r.restaurants);
      this.paiements.set(r.paiements);
      this.livraisons.set(r.livraisons);
      this.chargement.set(false);
    });
  }

  protected pourcentage(s: StatutCommande): number {
    const total = this.commandes()?.length ?? 0;
    return total ? (this.parStatut()[s] / total) * 100 : 0;
  }
}
