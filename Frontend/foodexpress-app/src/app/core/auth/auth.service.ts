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

  /** Connecté sans aucun rôle FoodExpress : compte créé par inscription, pas encore validé */
  /** Seul un compte purement client commande pour lui-même */
  readonly peutAcheter = computed(() => this.estClient() && !this.estAdmin() && !this.estRestaurateur() && !this.estLivreur());
  readonly sansRole = computed(() => this.connecte() && this.roles().length === 0);
  /** Demande refusée par l'admin */
  readonly demandeRefusee = computed(() => this.sansRole() && this.profil()?.statutDemande === 'REFUSEE');
  /** Validée par l'admin, mais le jeton actuel n'a pas encore le rôle : il faut se reconnecter */
  readonly compteValide = computed(() => this.sansRole() && !!this.profil()?.role && !this.profil()?.statutDemande);
  /** En attente de validation (y compris tant que le profil n'est pas encore chargé) */
  readonly enAttente = computed(() => this.sansRole() && !this.demandeRefusee() && !this.compteValide());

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
    // En attente : le profil est relu régulièrement pour voir la validation ou le refus de l'admin
    effect((onCleanup) => {
      if (!this.enAttente()) return;
      const minuterie = setInterval(() => void this.chargerProfil(true), 15_000);
      const auRetour = () => document.visibilityState === 'visible' && void this.chargerProfil(true);
      document.addEventListener('visibilitychange', auRetour);
      onCleanup(() => {
        clearInterval(minuterie);
        document.removeEventListener('visibilitychange', auRetour);
      });
    });
    this.synchroniser();
  }

  aUnRole(...roles: Role[]): boolean {
    return roles.some((r) => this.roles().includes(r));
  }

  connexion(redirection?: string): Promise<void> {
    return this.keycloak.login({ redirectUri: window.location.origin + (redirection ?? window.location.pathname) });
  }

  /** Page d'inscription Keycloak, retour sur la page actuelle */
  inscription(redirection?: string): Promise<void> {
    return this.keycloak.register({ redirectUri: window.location.origin + (redirection ?? window.location.pathname) });
  }

  /** Après validation : nouvelle connexion (session Keycloak déjà ouverte) pour obtenir un jeton avec le rôle */
  reconnexion(): Promise<void> {
    return this.keycloak.login({ redirectUri: window.location.href });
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
          // rôle attribué à l'instant par le backend : on rafraîchit le jeton
          if (p.role === 'CLIENT' && !p.statutDemande && this.roles().length === 0) {
            void this.keycloak.updateToken(-1);
          }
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
