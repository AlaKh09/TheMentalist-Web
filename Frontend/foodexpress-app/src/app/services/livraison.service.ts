import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { LivraisonResponse, Livreur, LivreurRequest } from '../models';

/** livraison-service : /api/livraisons/**, /api/livreurs/** */
@Injectable({ providedIn: 'root' })
export class LivraisonService {
  private readonly http = inject(HttpClient);

  lister(): Observable<LivraisonResponse[]> {
    return this.http.get<LivraisonResponse[]>('/api/livraisons');
  }

  trouver(id: number): Observable<LivraisonResponse> {
    return this.http.get<LivraisonResponse>(`/api/livraisons/${id}`);
  }

  /** Crée la livraison d'une commande et l'affecte à un livreur disponible */
  creerPourCommande(commandeId: number, livreurId?: number): Observable<LivraisonResponse> {
    return this.http.post<LivraisonResponse>(`/api/livraisons/commande/${commandeId}${livreurId ? `?livreurId=${livreurId}` : ''}`, {});
  }

  /** ASSIGNEE -> EN_COURS */
  demarrer(id: number): Observable<LivraisonResponse> {
    return this.http.patch<LivraisonResponse>(`/api/livraisons/${id}/demarrer`, {});
  }

  /** EN_COURS -> LIVREE */
  terminer(id: number): Observable<LivraisonResponse> {
    return this.http.patch<LivraisonResponse>(`/api/livraisons/${id}/terminer`, {});
  }

  changerDisponibilite(statut: 'DISPONIBLE' | 'INDISPONIBLE'): Observable<Livreur> {
    return this.http.patch<Livreur>(`/api/livreurs/me/disponibilite?statut=${statut}`, {});
  }

  livreurs(): Observable<Livreur[]> {
    return this.http.get<Livreur[]>('/api/livreurs');
  }

  creerLivreur(livreur: LivreurRequest): Observable<Livreur> {
    return this.http.post<Livreur>('/api/livreurs', livreur);
  }

  modifierLivreur(id: number, livreur: LivreurRequest): Observable<Livreur> {
    return this.http.put<Livreur>(`/api/livreurs/${id}`, livreur);
  }

  supprimerLivreur(id: number): Observable<void> {
    return this.http.delete<void>(`/api/livreurs/${id}`);
  }
}
