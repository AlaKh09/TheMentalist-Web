import { Injectable, computed, effect, inject, signal } from '@angular/core';
import { KEYCLOAK_EVENT_SIGNAL, KeycloakEventType } from 'keycloak-angular';
import Keycloak from 'keycloak-js';
import { firstValueFrom } from 'rxjs';
import { Role, UserResponse } from '../../models';
import { UserService } from '../../services/user.service';

const ROLES: Role[] = ['CLIENT', 'RESTAURATEUR', 'LIVREUR', 'ADMIN'];

/** État de connexion (Keycloak) + profil user-service (/api/User/me) */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly keycloak = inject(Keycloak);
  private readonly userService = inject(UserService);
  private readonly evenement = inject(KEYCLOAK_EVENT_SIGNAL);

  readonly connecte = signal(false);
  readonly roles = signal<Role[]>([]);
  readonly nomUtilisateur = signal<string>('');
  readonly profil = signal<UserResponse | null>(null);

  readonly estClient = computed(() => this.roles().includes('CLIENT'));
  readonly estRestaurateur = computed(() => this.roles().includes('RESTAURATEUR'));
  readonly estLivreur = computed(() => this.roles().includes('LIVREUR'));
  readonly estAdmin = computed(() => this.roles().includes('ADMIN'));

  private chargementProfil: Promise<UserResponse | null> | null = null;

  constructor() {
    effect(() => {
      const type = this.evenement().type;
      if (
        type === KeycloakEventType.Ready ||
        type === KeycloakEventType.AuthSuccess ||
        type === KeycloakEventType.AuthRefreshSuccess ||
        type === KeycloakEventType.AuthLogout ||
        type === KeycloakEventType.AuthRefreshError
      ) {
        this.synchroniser();
      }
    });
    this.synchroniser();
  }

  aUnRole(...roles: Role[]): boolean {
    return roles.some((r) => this.roles().includes(r));
  }

  connexion(redirection?: string): Promise<void> {
    return this.keycloak.login({ redirectUri: window.location.origin + (redirection ?? window.location.pathname) });
  }

  deconnexion(): Promise<void> {
    return this.keycloak.logout({ redirectUri: `${window.location.origin}/` });
  }

  /** Profil user-service (créé à la 1re connexion), mis en cache */
  chargerProfil(forcer = false): Promise<UserResponse | null> {
    if (!this.connecte()) return Promise.resolve(null);
    if (forcer || !this.chargementProfil) {
      this.chargementProfil = firstValueFrom(this.userService.moi())
        .then((p) => {
          this.profil.set(p);
          return p;
        })
        .catch(() => {
          this.chargementProfil = null;
          return null;
        });
    }
    return this.chargementProfil;
  }

  private synchroniser(): void {
    const connecte = !!this.keycloak.authenticated;
    const etaitConnecte = this.connecte();
    this.connecte.set(connecte);
    const rolesToken = this.keycloak.realmAccess?.roles ?? [];
    this.roles.set(ROLES.filter((r) => rolesToken.includes(r)));
    const token = this.keycloak.tokenParsed as { preferred_username?: string; given_name?: string } | undefined;
    this.nomUtilisateur.set(token?.given_name || token?.preferred_username || '');
    if (!connecte) {
      this.profil.set(null);
      this.chargementProfil = null;
    } else if (!etaitConnecte) {
      void this.chargerProfil();
    }
  }
}
