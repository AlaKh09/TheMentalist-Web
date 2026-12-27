import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { silencieux } from '../core/interceptors/http-context';
import { AdminUserRequest, Adresse, UserResponse, UserUpdateRequest, ValidationDemandeResponse } from '../models';

/** user-service : /api/User/**, /api/Adresse/** */
@Injectable({ providedIn: 'root' })
export class UserService {
  private readonly http = inject(HttpClient);

  nomClient(id: number): Observable<{ nom: string }> {
    return this.http.get<{ nom: string }>(`/api/User/nom/${id}`);
  }
  private readonly user = '/api/User';
  private readonly adresse = '/api/Adresse';

  moi(): Observable<UserResponse> {
    return this.http.get<UserResponse>(`${this.user}/me`);
  }

  modifierMoi(req: UserUpdateRequest): Observable<UserResponse> {
    return this.http.put<UserResponse>(`${this.user}/me`, req);
  }

  trouver(id: number): Observable<UserResponse> {
    return this.http.get<UserResponse>(`${this.user}/afficheruser/${id}`, silencieux());
  }

  /** ADMIN */
  lister(): Observable<UserResponse[]> {
    return this.http.get<UserResponse[]>(`${this.user}/afficherusertout`);
  }

  /** ADMIN : objet complet (nom, prénom, email, téléphone, rôle, statut) */
  modifierAdmin(id: number, req: AdminUserRequest): Observable<UserResponse> {
    return this.http.put<UserResponse>(`${this.user}/admin/modifier/${id}`, req);
  }

  /** ADMIN : demandes de compte en attente (inscriptions sans rôle) */
  demandes(): Observable<UserResponse[]> {
    return this.http.get<UserResponse[]>(`${this.user}/admin/demandes`);
  }

  /** ADMIN : attribue le rôle demandé dans Keycloak (et crée la fiche livreur pour un LIVREUR) */
  validerDemande(id: number): Observable<ValidationDemandeResponse> {
    return this.http.post<ValidationDemandeResponse>(`${this.user}/admin/demandes/${id}/valider`, null);
  }

  /** ADMIN : compte BLOQUE, demande REFUSEE */
  refuserDemande(id: number): Observable<UserResponse> {
    return this.http.post<UserResponse>(`${this.user}/admin/demandes/${id}/refuser`, null);
  }

  /** ADMIN */
  supprimer(id: number): Observable<void> {
    return this.http.delete<void>(`${this.user}/supprimer/${id}`);
  }

  /** Toutes les adresses (pas d'endpoint « mes adresses » côté backend) */
  listerAdresses(): Observable<Adresse[]> {
    return this.http.get<Adresse[]>(`${this.adresse}/afficheradressetout`, silencieux());
  }

  ajouterAdresse(adresse: Adresse): Observable<Adresse> {
    return this.http.post<Adresse>(`${this.adresse}/ajouter`, adresse);
  }

  supprimerAdresse(id: number): Observable<void> {
    return this.http.delete<void>(`${this.adresse}/supprimer/${id}`);
  }
}
