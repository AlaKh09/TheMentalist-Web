import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { silencieux } from '../core/interceptors/http-context';
import { ProduitRequest, ProduitResponse, RestaurantRequest, RestaurantResponse } from '../models';

/** restaurant-microservice : /restaurants/**, /produits/** */
@Injectable({ providedIn: 'root' })
export class RestaurantService {
  private readonly http = inject(HttpClient);

  lister(): Observable<RestaurantResponse[]> {
    return this.http.get<RestaurantResponse[]>('/restaurants');
  }

  trouver(id: number): Observable<RestaurantResponse> {
    return this.http.get<RestaurantResponse>(`/restaurants/${id}`);
  }

  /** Erreurs silencieuses : utilisé par la vérification du panier, qui gère 404 elle-même */
  trouverSilencieux(id: number): Observable<RestaurantResponse> {
    return this.http.get<RestaurantResponse>(`/restaurants/${id}`, silencieux());
  }

  produit(id: number): Observable<ProduitResponse> {
    return this.http.get<ProduitResponse>(`/produits/${id}`, silencieux());
  }

  produits(restaurantId: number): Observable<ProduitResponse[]> {
    return this.http.get<ProduitResponse[]>(`/restaurants/${restaurantId}/produits`);
  }

  /** RESTAURATEUR */
  mesRestaurants(): Observable<RestaurantResponse[]> {
    return this.http.get<RestaurantResponse[]>('/restaurants/mes-restaurants');
  }

  creer(req: RestaurantRequest): Observable<RestaurantResponse> {
    return this.http.post<RestaurantResponse>('/restaurants', req);
  }

  /** Le statut n'est pris en compte que pour un ADMIN */
  refuses(): Observable<number[]> {
    return this.http.get<number[]>('/restaurants/refuses');
  }

  changerOuverture(id: number, ouvert: boolean): Observable<RestaurantResponse> {
    return this.http.patch<RestaurantResponse>(`/restaurants/${id}/ouverture?ouvert=${ouvert}`, {});
  }

  modifier(id: number, req: RestaurantRequest): Observable<RestaurantResponse> {
    return this.http.put<RestaurantResponse>(`/restaurants/${id}`, req);
  }

  supprimer(id: number): Observable<void> {
    return this.http.delete<void>(`/restaurants/${id}`);
  }

  creerProduit(req: ProduitRequest): Observable<ProduitResponse> {
    return this.http.post<ProduitResponse>('/produits', req);
  }

  modifierProduit(id: number, req: ProduitRequest): Observable<ProduitResponse> {
    return this.http.put<ProduitResponse>(`/produits/${id}`, req);
  }

  supprimerProduit(id: number): Observable<void> {
    return this.http.delete<void>(`/produits/${id}`);
  }
}
