import { Injectable, computed, signal } from '@angular/core';
import { LigneRequest, ProduitResponse, RestaurantResponse } from '../models';

export interface ArticlePanier {
  produit: ProduitResponse;
  quantite: number;
}

interface EtatPanier {
  restaurantId: number | null;
  restaurantNom: string | null;
  articles: ArticlePanier[];
}

const CLE = 'foodexpress-panier';
const VIDE: EtatPanier = { restaurantId: null, restaurantNom: null, articles: [] };

/** Panier d'UN seul restaurant, conservé dans le localStorage */
@Injectable({ providedIn: 'root' })
export class PanierService {
  private readonly etat = signal<EtatPanier>(this.charger());

  readonly articles = computed(() => this.etat().articles);
  readonly restaurantId = computed(() => this.etat().restaurantId);
  readonly restaurantNom = computed(() => this.etat().restaurantNom);
  readonly nombreArticles = computed(() => this.articles().reduce((n, a) => n + a.quantite, 0));
  readonly total = computed(() => this.articles().reduce((t, a) => t + a.produit.prix * a.quantite, 0));
  readonly estVide = computed(() => this.articles().length === 0);

  /** Faux si le panier contient déjà les produits d'un autre restaurant */
  peutAjouter(restaurantId: number): boolean {
    const actuel = this.etat().restaurantId;
    return actuel === null || actuel === restaurantId || this.estVide();
  }

  ajouter(restaurant: RestaurantResponse, produit: ProduitResponse, quantite = 1): void {
    const etat = this.peutAjouter(restaurant.id) ? this.etat() : VIDE;
    const articles = [...etat.articles];
    const existant = articles.find((a) => a.produit.id === produit.id);
    if (existant) {
      existant.quantite += quantite;
    } else {
      articles.push({ produit, quantite });
    }
    this.mettreAJour({ restaurantId: restaurant.id, restaurantNom: restaurant.nom, articles });
  }

  changerQuantite(produitId: number, quantite: number): void {
    if (quantite <= 0) {
      this.retirer(produitId);
      return;
    }
    const articles = this.etat().articles.map((a) => (a.produit.id === produitId ? { ...a, quantite } : a));
    this.mettreAJour({ ...this.etat(), articles });
  }

  retirer(produitId: number): void {
    const articles = this.etat().articles.filter((a) => a.produit.id !== produitId);
    this.mettreAJour(articles.length ? { ...this.etat(), articles } : VIDE);
  }

  vider(): void {
    this.mettreAJour(VIDE);
  }

  lignes(): LigneRequest[] {
    return this.articles().map((a) => ({ produitId: a.produit.id, quantite: a.quantite }));
  }

  private mettreAJour(etat: EtatPanier): void {
    this.etat.set(etat);
    try {
      localStorage.setItem(CLE, JSON.stringify(etat));
    } catch {
      // stockage indisponible (navigation privée, quota) : le panier reste en mémoire
    }
  }

  private charger(): EtatPanier {
    try {
      const brut = localStorage.getItem(CLE);
      if (!brut) return VIDE;
      const etat = JSON.parse(brut) as EtatPanier;
      return Array.isArray(etat.articles) ? etat : VIDE;
    } catch {
      return VIDE;
    }
  }
}
