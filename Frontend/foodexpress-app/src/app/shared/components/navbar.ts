import { Notifications } from './notifications';
import { Component, computed, inject } from '@angular/core';
import { Router, RouterLink, RouterLinkActive } from '@angular/router';
import { MatBadgeModule } from '@angular/material/badge';
import { MatButtonModule } from '@angular/material/button';
import { MatDividerModule } from '@angular/material/divider';
import { MatIconModule } from '@angular/material/icon';
import { MatMenuModule } from '@angular/material/menu';
import { MatToolbarModule } from '@angular/material/toolbar';
import { AuthService } from '../../core/auth/auth.service';
import { MenuMobile, navigationPour } from '../../core/navigation';
import { DemandesCompteService } from '../../core/demandes-compte.service';
import { PanierService } from '../../services/panier.service';
import { LibellePipe } from '../pipes/libelle.pipe';
import { Logo } from './logo';

@Component({
  selector: 'fx-navbar',
  imports: [
    RouterLink,
    RouterLinkActive,
    MatToolbarModule,
    MatButtonModule,
    MatIconModule,
    MatMenuModule,
    MatBadgeModule,
    MatDividerModule,
    LibellePipe,
    Logo,
    Notifications,
  ],
  template: `
    <mat-toolbar class="navbar">
      <button mat-icon-button class="burger" (click)="menuMobile.basculer()" aria-label="Menu">
        <mat-icon>menu</mat-icon>
      </button>

      <a routerLink="/" class="accueil" aria-label="Accueil FoodExpress"><fx-logo [taille]="36" /></a>

      <nav class="liens">
        @for (lien of nav().liens; track lien.chemin) {
          <a mat-button [routerLink]="lien.chemin" routerLinkActive="actif" [routerLinkActiveOptions]="{ exact: !!lien.exact }">
            {{ lien.libelle }}
          </a>
        }
        @for (groupe of nav().groupes; track groupe.libelle) {
          <button mat-button [matMenuTriggerFor]="menuGroupe" [class.actif]="groupeActif(groupe.liens)">
            <span [matBadge]="badge(groupe.libelle)" matBadgeOverlap="false" matBadgeSize="small" [attr.aria-label]="groupe.libelle + (badge(groupe.libelle) ? ', ' + badge(groupe.libelle) + ' demande(s) en attente' : '')">{{ groupe.libelle }}</span>
            <mat-icon iconPositionEnd>expand_more</mat-icon>
          </button>
          <mat-menu #menuGroupe="matMenu">
            @for (lien of groupe.liens; track lien.chemin) {
              <a mat-menu-item [routerLink]="lien.chemin" routerLinkActive="menu-actif">
                <mat-icon>{{ lien.icone }}</mat-icon>{{ lien.libelle }}
                @if (lien.chemin === '/admin/utilisateurs' && demandes.nombre()) {
                  <span class="pastille">{{ demandes.nombre() }}</span>
                }
              </a>
            }
          </mat-menu>
        }
      </nav>

      <span class="espace"></span>

      @if (afficherPanier()) {
        <a mat-icon-button routerLink="/client/panier" aria-label="Panier">
          <mat-icon [matBadge]="panier.nombreArticles() || null">shopping_cart</mat-icon>
        </a>
      }

      @if (auth.connecte()) {
        <fx-notifications />
        <button mat-button [matMenuTriggerFor]="menuCompte" class="compte">
          <mat-icon>account_circle</mat-icon>
          <span class="nom">{{ auth.nomUtilisateur() }}</span>
        </button>
        <mat-menu #menuCompte="matMenu">
          <div class="menu-entete">
            @for (r of auth.roles(); track r) {
              <span class="role">{{ r | libelle }}</span>
            } @empty {
              <span class="role">{{ auth.demandeRefusee() ? 'Demande refusée' : auth.compteValide() ? 'Compte validé' : 'En attente de validation' }}</span>
            }
          </div>
          <mat-divider />
          @if (!auth.sansRole()) {
            <a mat-menu-item routerLink="/client/profil"><mat-icon>person</mat-icon>Mon profil</a>
          }
          <button mat-menu-item (click)="auth.deconnexion()"><mat-icon>logout</mat-icon>Déconnexion</button>
        </mat-menu>
      } @else {
        <button mat-button (click)="auth.inscription()" class="inscription" aria-label="Créer un compte">
          <mat-icon>person_add</mat-icon><span class="texte-bouton">Créer un compte</span>
        </button>
        <button mat-flat-button (click)="auth.connexion()"><mat-icon>login</mat-icon>Connexion</button>
      }
    </mat-toolbar>
  `,
  styles: `
    .navbar {
      position: sticky;
      top: 0;
      z-index: 100;
      background: var(--fx-carte);
      border-bottom: 1px solid var(--fx-bordure);
      color: var(--fx-texte);
      gap: 0.4rem;
    }
    .accueil { text-decoration: none; margin-right: 1rem; display: inline-flex; }
    .liens { display: flex; gap: 0.15rem; align-items: center; }
    .liens a,
    .liens button { color: var(--fx-texte-3); }
    .liens .actif { color: #fff; background: rgba(231, 0, 19, 0.18); }
    .espace { flex: 1; }
    .inscription { color: var(--fx-texte); }
    .pastille {
      margin-left: auto;
      padding: 0 0.45rem;
      min-width: 1.3rem;
      border-radius: 999px;
      background: var(--fx-rouge);
      color: #fff;
      font-size: 0.75rem;
      font-weight: 600;
      text-align: center;
    }
    .burger { display: none; }
    .menu-entete { display: flex; gap: 0.3rem; padding: 0.5rem 1rem; flex-wrap: wrap; }
    .role {
      background: rgba(231, 0, 19, 0.18);
      color: var(--fx-rose);
      border: 1px solid rgba(255, 77, 94, 0.4);
      border-radius: 999px;
      padding: 0.1rem 0.6rem;
      font-size: 0.75rem;
      font-weight: 600;
    }
    @media (max-width: 960px) {
      .liens { display: none; }
      .burger { display: inline-flex; }
      .nom { display: none; }
    }
    @media (max-width: 600px) {
      .navbar { gap: 0; padding: 0 5px; }
      .accueil { margin-right: 0; }
      .compte { min-width: 40px; padding: 0 4px; }
      .texte-bouton { display: none; }
      .inscription { min-width: 0; padding: 0 8px; }
      .inscription mat-icon { margin: 0; }
    }
  `,
})
export class Navbar {
  protected readonly auth = inject(AuthService);
  protected readonly panier = inject(PanierService);
  protected readonly menuMobile = inject(MenuMobile);
  protected readonly demandes = inject(DemandesCompteService);
  private readonly router = inject(Router);

  /** Nombre de demandes de compte en attente, sur le menu Gestion de l'admin */
  protected badge(groupe: string): number | null {
    return groupe === 'Gestion' && this.demandes.nombre() ? this.demandes.nombre() : null;
  }

  protected readonly nav = computed(() => navigationPour(this.auth.roles()));
  /** Client : toujours ; admin : dès qu'il a commencé un panier */
  protected readonly afficherPanier = computed(() => this.auth.peutAcheter());

  protected groupeActif(liens: { chemin: string }[]): boolean {
    return liens.some((l) => this.router.url.startsWith(l.chemin));
  }
}
