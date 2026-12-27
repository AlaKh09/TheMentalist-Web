import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { Livreur, UserResponse } from '../../models';
import { AuthService } from './auth.service';

export interface LivreurCourant {
  profil: UserResponse | null;
  /** Entité Livreur dont clientid = iduser du compte connecté, ou null si aucune */
  livreur: Livreur | null;
}

/**
 * Le livraison-service ne connaît pas Keycloak : on relie le compte au livreur
 * par Livreur.clientid === iduser (user-service /api/User/me).
 */
@Injectable({ providedIn: 'root' })
export class LivreurCourantService {
  private readonly auth = inject(AuthService);
  private readonly http = inject(HttpClient);

  async trouver(): Promise<LivreurCourant> {
    const profil = await this.auth.chargerProfil();
    if (!profil) return { profil: null, livreur: null };
    try {
      const livreur = await firstValueFrom(this.http.get<Livreur>('/api/livreurs/me'));
      return { profil, livreur };
    } catch (erreur) {
      // 404 : aucune fiche pour ce compte
      if (erreur instanceof HttpErrorResponse && erreur.status === 404) return { profil, livreur: null };
      throw erreur;
    }
  }
}
