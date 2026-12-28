import { ImageFx } from '../../shared/image';
import { Component, computed, effect, inject, input, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatIconModule } from '@angular/material/icon';
import { forkJoin } from 'rxjs';
import { AuthService } from '../../core/auth/auth.service';
import { NotificationService } from '../../core/notification.service';
import { ProduitResponse, RestaurantResponse, statutProduit } from '../../models';
import { PanierService } from '../../services/panier.service';
import { RestaurantService } from '../../services/restaurant.service';
import { ConfirmDialog } from '../../shared/components/confirm-dialog';
import { EmptyState } from '../../shared/components/empty-state';
import { Loading } from '../../shared/components/loading';
import { StatusBadge } from '../../shared/components/status-badge';
import { PrixPipe } from '../../shared/pipes/prix.pipe';

@Component({
  selector: 'fx-restaurant-detail',
  imports: [ImageFx, RouterLink, MatButtonModule, MatIconModule, Loading, EmptyState, StatusBadge, PrixPipe],
  template: `
    <div class="page">
      @if (chargement()) {
        <fx-chargement />
      } @else if (restaurant(); as r) {
        <a mat-button routerLink="/restos"><mat-icon>arrow_back</mat-icon>Tous les restaurants</a>

        <section class="entete carte">
          <div class="icone"><mat-icon>storefront</mat-icon></div>
          <div class="infos">
            <div class="titre">
              <h1>{{ r.nom }}</h1>
              <fx-statut [statut]="r.statut" />
            </div>
            <p class="texte-gris">{{ r.description || 'Cuisine maison préparée avec soin.' }}</p>
            <div class="contacts">
              <span><mat-icon>place</mat-icon>{{ r.adresse }}</span>
              <span><mat-icon>call</mat-icon>{{ r.telephone }}</span>
              <span><mat-icon>mail</mat-icon>{{ r.email }}</span>
            </div>
          </div>
        </section>

        @if (r.statut !== 'OUVERT') {
          <p class="alerte"><mat-icon>info</mat-icon>Ce restaurant ne prend pas de commandes pour le moment.</p>
        }

        <div class="page-titre menu-titre">
          <h1><mat-icon>menu_book</mat-icon>Menu</h1>
          @if (panier.restaurantId() === r.id && !panier.estVide()) {
            <a mat-flat-button routerLink="/client/panier">
              <mat-icon>shopping_cart</mat-icon>Voir le panier · {{ panier.total() | prix }}
            </a>
          }
        </div>

        @if (produits().length === 0) {
          <fx-vide icone="no_meals" message="Ce restaurant n'a pas encore de produits" />
        } @else {
          <div class="grille">
            @for (p of produits(); track p.id) {
              <article class="produit carte" [class.indispo]="!p.disponibilite">
                <div class="haut">
                  <fx-image [url]="'/produits/' + p.id + '/image'" />
                  <h3>{{ p.nom }}</h3>
                  <span class="prix">{{ p.prix | prix }}</span>
                </div>
                <p class="texte-gris">{{ p.description || '—' }}</p>
                <div class="bas">
                  <fx-statut [statut]="statutProduit(p)" />
                  @if (peutCommander() && p.disponibilite) {
                    <button mat-flat-button (click)="ajouter(r, p)">
                      <mat-icon>add_shopping_cart</mat-icon>Ajouter
                    </button>
                  }
                </div>
                @if (quantiteDansPanier(p.id); as q) {
                  <span class="dans-panier">{{ q }} dans le panier</span>
                }
              </article>
            }
          </div>
        }

        @if (!auth.connecte() && r.statut === 'OUVERT') {
          <p class="alerte info">
            <mat-icon>login</mat-icon>
            <span>Connectez-vous avec un compte client pour commander.</span>
            <button mat-stroked-button (click)="auth.connexion()">Connexion</button>
          </p>
        }
      } @else {
        <fx-vide icone="storefront" message="Restaurant introuvable">
          <a mat-flat-button routerLink="/restos">Retour aux restaurants</a>
        </fx-vide>
      }
    </div>
  `,
  styles: `
    .entete { display: flex; gap: 1.5rem; align-items: center; margin: 1rem 0 1.5rem; flex-wrap: wrap; }
    .icone {
      width: 96px;
      height: 96px;
      border-radius: 24px;
      background: var(--fx-rouge);
      display: grid;
      place-items: center;
    }
    .icone mat-icon { color: #fff; font-size: 52px; width: 52px; height: 52px; }
    .infos { flex: 1; min-width: 240px; }
    .titre { display: flex; align-items: center; gap: 0.8rem; flex-wrap: wrap; }
    .titre h1 { margin: 0; }
    .contacts { display: flex; flex-wrap: wrap; gap: 1.2rem; font-size: 0.9rem; }
    .contacts span { display: inline-flex; align-items: center; gap: 0.3rem; }
    .contacts mat-icon { font-size: 18px; width: 18px; height: 18px; color: var(--fx-rouge); }
    .menu-titre { margin-top: 1rem; }
    .produit { display: flex; flex-direction: column; gap: 0.5rem; position: relative; }
    .produit.indispo { opacity: 0.6; }
    .haut { display: flex; justify-content: space-between; gap: 0.5rem; }
    .haut h3 { margin: 0; font-size: 1.05rem; }
    .produit p { flex: 1; margin: 0; font-size: 0.9rem; }
    .bas { display: flex; justify-content: space-between; align-items: center; }
    .dans-panier {
      position: absolute;
      top: -10px;
      right: 12px;
      background: var(--fx-rouge);
      color: #fff;
      font-size: 0.75rem;
      padding: 0.1rem 0.6rem;
      border-radius: 999px;
    }
    .alerte.info { margin-top: 1.5rem; }
  `,
})
export class RestaurantDetailPage {
  protected readonly statutProduit = statutProduit;
  /** Paramètre de route :id (withComponentInputBinding) */
  readonly id = input.required<string>();

  protected readonly auth = inject(AuthService);
  protected readonly panier = inject(PanierService);
  private readonly restaurantService = inject(RestaurantService);
  private readonly notification = inject(NotificationService);
  private readonly dialog = inject(MatDialog);

  protected readonly chargement = signal(true);
  protected readonly restaurant = signal<RestaurantResponse | null>(null);
  protected readonly produits = signal<ProduitResponse[]>([]);
  protected readonly peutCommander = computed(
    () => this.auth.peutAcheter() && this.restaurant()?.statut === 'OUVERT',
  );

  constructor() {
    effect(() => {
      const id = Number(this.id());
      this.chargement.set(true);
      forkJoin({ r: this.restaurantService.trouver(id), p: this.restaurantService.produits(id) }).subscribe({
        next: ({ r, p }) => {
          this.restaurant.set(r);
          this.produits.set(p);
          this.chargement.set(false);
        },
        error: () => {
          this.restaurant.set(null);
          this.chargement.set(false);
        },
      });
    });
  }

  protected quantiteDansPanier(produitId: number): number {
    return this.panier.articles().find((a) => a.produit.id === produitId)?.quantite ?? 0;
  }

  protected ajouter(restaurant: RestaurantResponse, produit: ProduitResponse): void {
    if (this.panier.peutAjouter(restaurant.id)) {
      this.panier.ajouter(restaurant, produit);
      this.notification.succes(`${produit.nom} ajouté au panier`);
      return;
    }
    this.dialog
      .open(ConfirmDialog, {
        data: {
          titre: 'Changer de restaurant ?',
          message: `Votre panier contient des produits de « ${this.panier.restaurantNom()} ». Un panier ne peut contenir que les produits d'un seul restaurant. Vider le panier et ajouter ce produit ?`,
          confirmer: 'Vider et ajouter',
        },
      })
      .afterClosed()
      .subscribe((ok) => {
        if (ok) {
          this.panier.vider();
          this.panier.ajouter(restaurant, produit);
          this.notification.succes(`${produit.nom} ajouté au panier`);
        }
      });
  }
}
