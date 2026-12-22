import { Injectable, inject } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { Livreur, UserResponse } from '../../models';
import { LivraisonService } from '../../services/livraison.service';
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
  private readonly livraisonService = inject(LivraisonService);

  async trouver(): Promise<LivreurCourant> {
    const profil = await this.auth.chargerProfil();
    if (!profil) return { profil: null, livreur: null };
    const livreurs = await firstValueFrom(this.livraisonService.livreurs());
    return { profil, livreur: livreurs.find((l) => l.clientid === profil.iduser) ?? null };
  }
}
