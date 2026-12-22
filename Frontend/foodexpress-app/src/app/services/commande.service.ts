import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { silencieux } from '../core/interceptors/http-context';
import {
  AnnulationResponse,
  CommandeRequest,
  CommandeResponse,
  LigneRequest,
  LigneResponse,
  StatutCommande,
} from '../models';

/** commande-service : /api/commandes/** */
@Injectable({ providedIn: 'root' })
export class CommandeService {
  private readonly http = inject(HttpClient);
  private readonly base = '/api/commandes';

  creer(req: CommandeRequest): Observable<CommandeResponse> {
    return this.http.post<CommandeResponse>(this.base, req);
  }

  /** Pour un CLIENT, le backend ne renvoie que ses commandes */
  lister(filtres: { clientId?: number; restaurantId?: number } = {}): Observable<CommandeResponse[]> {
    let params = new HttpParams();
    if (filtres.clientId != null) params = params.set('clientId', filtres.clientId);
    if (filtres.restaurantId != null) params = params.set('restaurantId', filtres.restaurantId);
    return this.http.get<CommandeResponse[]>(this.base, { params });
  }

  trouver(id: number): Observable<CommandeResponse> {
    return this.http.get<CommandeResponse>(`${this.base}/${id}`);
  }

  /** RESTAURATEUR, LIVREUR, ADMIN */
  changerStatut(id: number, statut: StatutCommande): Observable<CommandeResponse> {
    return this.http.patch<CommandeResponse>(`${this.base}/${id}/statut`, { statut });
  }

  /** ADMIN */
  supprimer(id: number): Observable<void> {
    return this.http.delete<void>(`${this.base}/${id}`);
  }

  ajouterLigne(commandeId: number, req: LigneRequest): Observable<LigneResponse> {
    return this.http.post<LigneResponse>(`${this.base}/${commandeId}/lignes`, req);
  }

  modifierLigne(commandeId: number, ligneId: number, req: LigneRequest): Observable<LigneResponse> {
    return this.http.put<LigneResponse>(`${this.base}/${commandeId}/lignes/${ligneId}`, req);
  }

  supprimerLigne(commandeId: number, ligneId: number): Observable<void> {
    return this.http.delete<void>(`${this.base}/${commandeId}/lignes/${ligneId}`);
  }

  annuler(commandeId: number, motif: string): Observable<CommandeResponse> {
    return this.http.post<CommandeResponse>(`${this.base}/${commandeId}/annulation`, { motif });
  }

  /** 404 si la commande n'est pas annulée : erreur gérée par la page */
  annulation(commandeId: number): Observable<AnnulationResponse> {
    return this.http.get<AnnulationResponse>(`${this.base}/${commandeId}/annulation`, silencieux());
  }

  modifierMotif(commandeId: number, motif: string): Observable<AnnulationResponse> {
    return this.http.put<AnnulationResponse>(`${this.base}/${commandeId}/annulation`, { motif });
  }

  /** Pour un CLIENT : uniquement les annulations de ses commandes */
  annulations(): Observable<AnnulationResponse[]> {
    return this.http.get<AnnulationResponse[]>(`${this.base}/annulations`);
  }
}
