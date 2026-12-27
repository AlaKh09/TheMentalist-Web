import { HttpErrorResponse } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { NotificationService } from '../core/notification.service';
import { LigneRequest, ProduitResponse, RestaurantResponse, produitCommandable } from '../models';
import { RestaurantService } from './restaurant.service';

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
  private readonly restaurantService = inject(RestaurantService);
  private readonly notification = inject(NotificationService);
  private readonly etat = signal<EtatPanier>(this.charger());
  private verificationEnCours: Promise<void> | null = null;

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
      existant.quantite = Math.min(existant.quantite + quantite, produit.quantite);
    } else {
      articles.push({ produit, quantite: Math.min(quantite, produit.quantite) });
    }
    this.mettreAJour({ restaurantId: restaurant.id, restaurantNom: restaurant.nom, articles });
  }

  changerQuantite(produitId: number, quantite: number): void {
    if (quantite <= 0) {
      this.retirer(produitId);
      return;
    }
    const articles = this.etat().articles.map((a) => (a.produit.id === produitId ? { ...a, quantite: Math.min(quantite, a.produit.quantite) } : a));
    this.mettreAJour({ ...this.etat(), articles });
  }

  retirer(produitId: number): void {
    const articles = this.etat().articles.filter((a) => a.produit.id !== produitId);
    this.mettreAJour(articles.length ? { ...this.etat(), articles } : VIDE);
  }

  vider(): void {
    this.mettreAJour(VIDE);
  }

  /**
   * Revérifie le panier auprès de l'API (GET /restaurants/{id} puis GET /produits/{id}) :
   * - restaurant supprimé (404) : panier vidé ;
   * - produit supprimé (404), indisponible ou en rupture : retiré, avec un message ;
   * - sinon le produit est mis à jour (prix, stock) avec la version du serveur.
   * Une autre erreur (réseau, 5xx) ne retire rien : le panier reste tel quel.
   */
  verifier(): Promise<void> {
    this.verificationEnCours ??= this.executerVerification().finally(() => (this.verificationEnCours = null));
    return this.verificationEnCours;
  }

  private async executerVerification(): Promise<void> {
    const { restaurantId, restaurantNom, articles } = this.etat();
    if (restaurantId === null || articles.length === 0) return;

    try {
      await firstValueFrom(this.restaurantService.trouverSilencieux(restaurantId));
    } catch (e) {
      if (introuvable(e)) {
        this.vider();
        this.notification.info(`${restaurantNom ?? 'Le restaurant'} n’existe plus : le panier a été vidé`);
      }
      return;
    }

    const resultats = await Promise.all(
      articles.map(async (a) => {
        try {
          return { a, frais: await firstValueFrom(this.restaurantService.produit(a.produit.id)), retire: false };
        } catch (e) {
          return { a, frais: null, retire: introuvable(e) };
        }
      }),
    );

    const retires: string[] = [];
    for (const { a, frais, retire } of resultats) {
      if (retire || (frais && !produitCommandable(frais))) {
        retires.push(a.produit.nom);
        this.retirer(a.produit.id);
      } else if (frais) {
        this.remplacerProduit(frais);
      }
    }
    if (retires.length) {
      const sujet = retires.length === 1 ? `${retires[0]} a été retiré` : `${retires.join(', ')} ont été retirés`;
      this.notification.info(`${sujet} du panier : produit plus disponible`);
    }
  }

  private remplacerProduit(produit: ProduitResponse): void {
    const etat = this.etat();
    if (!etat.articles.some((a) => a.produit.id === produit.id)) return;
    const articles = etat.articles.map((a) => (a.produit.id === produit.id ? { ...a, produit } : a));
    this.mettreAJour({ ...etat, articles });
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

function introuvable(e: unknown): boolean {
  return e instanceof HttpErrorResponse && e.status === 404;
}
