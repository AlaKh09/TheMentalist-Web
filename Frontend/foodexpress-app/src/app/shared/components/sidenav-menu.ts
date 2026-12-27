import { Component, computed, inject } from '@angular/core';
import { RouterLink, RouterLinkActive } from '@angular/router';
import { MatIconModule } from '@angular/material/icon';
import { MatListModule } from '@angular/material/list';
import { AuthService } from '../../core/auth/auth.service';
import { MenuMobile, navigationPour } from '../../core/navigation';
import { Logo } from './logo';

/** Menu burger (petit écran) : tous les liens du rôle, groupes compris */
@Component({
  selector: 'fx-sidenav-menu',
  imports: [RouterLink, RouterLinkActive, MatListModule, MatIconModule, Logo],
  template: `
    <div class="entete"><fx-logo [taille]="32" /></div>
    <mat-nav-list (click)="menuMobile.fermer()">
      <a mat-list-item routerLink="/" routerLinkActive="actif" [routerLinkActiveOptions]="{ exact: true }">
        <mat-icon matListItemIcon>home</mat-icon><span matListItemTitle>Accueil</span>
      </a>
      @for (lien of nav().liens; track lien.chemin) {
        <a mat-list-item [routerLink]="lien.chemin" routerLinkActive="actif" [routerLinkActiveOptions]="{ exact: !!lien.exact }">
          <mat-icon matListItemIcon>{{ lien.icone }}</mat-icon><span matListItemTitle>{{ lien.libelle }}</span>
        </a>
      }
      @for (groupe of nav().groupes; track groupe.libelle) {
        <h3 matSubheader>{{ groupe.libelle }}</h3>
        @for (lien of groupe.liens; track lien.chemin) {
          <a mat-list-item [routerLink]="lien.chemin" routerLinkActive="actif">
            <mat-icon matListItemIcon>{{ lien.icone }}</mat-icon><span matListItemTitle>{{ lien.libelle }}</span>
          </a>
        }
      }
      @if (auth.peutAcheter()) {
        <a mat-list-item routerLink="/client/panier" routerLinkActive="actif">
          <mat-icon matListItemIcon>shopping_cart</mat-icon><span matListItemTitle>Panier</span>
        </a>
      }
      @if (!auth.connecte()) {
        <a mat-list-item (click)="auth.connexion()">
          <mat-icon matListItemIcon>login</mat-icon><span matListItemTitle>Connexion</span>
        </a>
        <a mat-list-item (click)="auth.inscription()">
          <mat-icon matListItemIcon>person_add</mat-icon><span matListItemTitle>Créer un compte</span>
        </a>
      }
    </mat-nav-list>
  `,
  styles: `
    :host { display: block; width: 270px; }
    .entete { padding: 1rem 1.2rem; border-bottom: 1px solid var(--fx-bordure); }
    h3[matSubheader] { color: var(--fx-rouge-clair) !important; text-transform: uppercase; font-size: 0.75rem; letter-spacing: 0.05em; }
    .actif { background: rgba(231, 0, 19, 0.18) !important; }
    mat-icon { color: var(--fx-texte-3); }
  `,
})
export class SidenavMenu {
  protected readonly auth = inject(AuthService);
  protected readonly menuMobile = inject(MenuMobile);
  protected readonly nav = computed(() => navigationPour(this.auth.roles()));
}
