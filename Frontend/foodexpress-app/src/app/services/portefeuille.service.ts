import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { silencieux } from '../core/interceptors/http-context';
import { AjustementRequest, GainsResponse, PortefeuilleResponse, RetraitRequest, TransactionResponse } from '../models';

/** portefeuille-service : /api/portefeuilles/** (livreurId = id de l'entité Livreur) */
@Injectable({ providedIn: 'root' })
export class PortefeuilleService {
  private readonly http = inject(HttpClient);
  private readonly base = '/api/portefeuilles';

  verser(livreurId: number): Observable<PortefeuilleResponse> {
    return this.http.post<PortefeuilleResponse>(`/api/portefeuilles/${livreurId}/versement`, {});
  }

  /** Tous les portefeuilles */
  lister(): Observable<PortefeuilleResponse[]> {
    return this.http.get<PortefeuilleResponse[]>(this.base);
  }

  /** 404 si le livreur n'a pas encore de portefeuille : géré par la page */
  trouver(livreurId: number): Observable<PortefeuilleResponse> {
    return this.http.get<PortefeuilleResponse>(`${this.base}/${livreurId}`, silencieux());
  }

  transactions(livreurId: number): Observable<TransactionResponse[]> {
    return this.http.get<TransactionResponse[]>(`${this.base}/${livreurId}/transactions`);
  }

  gains(livreurId: number): Observable<GainsResponse> {
    return this.http.get<GainsResponse>(`${this.base}/${livreurId}/gains`);
  }

  retirer(livreurId: number, req: RetraitRequest): Observable<TransactionResponse> {
    return this.http.post<TransactionResponse>(`${this.base}/${livreurId}/retraits`, req);
  }

  /** ADMIN : crédit (montant > 0) ou débit (montant < 0) avec motif */
  ajuster(livreurId: number, req: AjustementRequest): Observable<TransactionResponse> {
    return this.http.post<TransactionResponse>(`${this.base}/${livreurId}/ajustements`, req);
  }
}
