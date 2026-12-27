import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { PanierService } from '../../services/panier.service';
import { EmptyState } from '../../shared/components/empty-state';
import { PrixPipe } from '../../shared/pipes/prix.pipe';

@Component({
  selector: 'fx-cart',
  imports: [RouterLink, MatButtonModule, MatIconModule, EmptyState, PrixPipe],
  template: `
    <div class="page">
      <div class="page-titre">
        <div>
          <h1><mat-icon>shopping_cart</mat-icon>Mon panier</h1>
          @if (!panier.estVide()) {
            <p>Restaurant : <a [routerLink]="['/restos', panier.restaurantId()]">{{ panier.restaurantNom() }}</a></p>
          }
        </div>
        @if (!panier.estVide()) {
          <button mat-button (click)="panier.vider()"><mat-icon>delete_sweep</mat-icon>Vider le panier</button>
        }
      </div>

      @if (panier.estVide()) {
        <fx-vide icone="remove_shopping_cart" message="Votre panier est vide">
          <a mat-flat-button routerLink="/restos">Choisir un restaurant</a>
        </fx-vide>
      } @else {
        <div class="disposition">
          <div class="carte articles">
            @for (a of panier.articles(); track a.produit.id) {
              <div class="article">
                <div class="nom">
                  <strong>{{ a.produit.nom }}</strong>
                  <span class="texte-gris">{{ a.produit.prix | prix }} / unité</span>
                </div>
                <div class="quantite">
                  <button mat-icon-button (click)="panier.changerQuantite(a.produit.id, a.quantite - 1)" aria-label="Moins">
                    <mat-icon>remove</mat-icon>
                  </button>
                  <span>{{ a.quantite }}</span>
                  <button mat-icon-button (click)="panier.changerQuantite(a.produit.id, a.quantite + 1)" aria-label="Plus">
                    <mat-icon>add</mat-icon>
                  </button>
                </div>
                <span class="texte-gris">{{ a.produit.quantite }} en stock</span>
                <span class="prix">{{ a.produit.prix * a.quantite | prix }}</span>
                <button mat-icon-button (click)="panier.retirer(a.produit.id)" aria-label="Retirer">
                  <mat-icon>close</mat-icon>
                </button>
              </div>
            }
          </div>

          <aside class="carte resume">
            <h2>Résumé</h2>
            <div class="ligne"><span>Articles</span><span>{{ panier.nombreArticles() }}</span></div>
            <div class="ligne total"><span>Total</span><span class="prix">{{ panier.total() | prix }}</span></div>
            <p class="texte-gris note">Le montant final est calculé par le restaurant à la validation.</p>
            <a mat-flat-button routerLink="/client/commander" class="pleine-largeur">
              <mat-icon>arrow_forward</mat-icon>Passer commande
            </a>
          </aside>
        </div>
      }
    </div>
  `,
  styles: `
    .disposition { display: grid; grid-template-columns: 1fr 320px; gap: 1.5rem; align-items: start; }
    @media (max-width: 860px) { .disposition { grid-template-columns: 1fr; } }
    .article {
      display: grid;
      grid-template-columns: 1fr auto 110px auto;
      align-items: center;
      gap: 0.8rem;
      padding: 0.8rem 0;
      border-bottom: 1px solid var(--fx-bordure);
    }
    .article:last-child { border-bottom: none; }
    .nom { display: flex; flex-direction: column; }
    .quantite { display: flex; align-items: center; gap: 0.2rem; }
    .quantite span { min-width: 1.5rem; text-align: center; font-weight: 600; }
    .article .prix { text-align: right; }
    .resume { position: sticky; top: 90px; }
    .ligne { display: flex; justify-content: space-between; margin: 0.6rem 0; }
    .total { font-size: 1.2rem; font-weight: 600; border-top: 1px solid var(--fx-bordure); padding-top: 0.8rem; }
    .note { font-size: 0.8rem; }
  `,
})
export class CartPage {
  protected readonly panier = inject(PanierService);

  constructor() {
    // Produits supprimés, indisponibles ou en rupture retirés ; restaurant supprimé : panier vidé
    void this.panier.verifier();
  }
}
