import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, map } from 'rxjs';
import { silencieux } from '../core/interceptors/http-context';
import { Paiement, PaiementRequest } from '../models';

/** paiement-service : /api/paiements/** (CLIENT et ADMIN) */
@Injectable({ providedIn: 'root' })
export class PaiementService {
  private readonly http = inject(HttpClient);
  private readonly base = '/api/paiements';

  /** Crée le paiement EN_ATTENTE (client et montant repris de la commande par le backend) */
  creer(req: PaiementRequest): Observable<Paiement> {
    return this.http.post<Paiement>(this.base, req);
  }

  /** Le serveur choisit entre validation manuelle et acceptation automatique. */
  simuler(id: string): Observable<Paiement> {
    return this.http.post<Paiement>(this.base + '/' + encodeURIComponent(id) + '/simulation', {jeton: 'test_4242'});
  }

  refuser(id: string): Observable<Paiement> {
    return this.http.post<Paiement>(this.base + '/' + encodeURIComponent(id) + '/refus', {});
  }

  /** Confirmation administrative. */
  confirmer(id: string): Observable<Paiement> {
    return this.http.post<Paiement>(`${this.base}/${id}/confirmation`, {});
  }

  trouver(id: string): Observable<Paiement> {
    return this.http.get<Paiement>(`${this.base}/${id}`);
  }

  /** CLIENT : ses paiements ; ADMIN : tous */
  lister(): Observable<Paiement[]> {
    return this.http.get<Paiement[]>(this.base);
  }

  /** Paiement d'une commande, ou null s'il n'existe pas encore (404 silencieux) */
  parCommande(commandeId: number): Observable<Paiement | null> {
    const params = new HttpParams().set('commandeId', commandeId);
    return this.http
      .get<Paiement[]>(this.base, { params, ...silencieux() })
      .pipe(map((liste) => liste[0] ?? null));
  }
}
