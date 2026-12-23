import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { AuthService } from '../../core/auth/auth.service';
import { EmptyState } from '../../shared/components/empty-state';

/** Page affichée par les guards à un utilisateur connecté sans rôle (au lieu de « Accès interdit ») */
@Component({
  selector: 'fx-account-pending',
  imports: [RouterLink, MatButtonModule, MatIconModule, EmptyState],
  template: `
    <div class="page">
      @if (auth.compteValide()) {
        <fx-vide icone="verified" message="Votre compte est validé : reconnectez-vous pour activer votre rôle.">
          <button mat-flat-button (click)="auth.reconnexion()"><mat-icon>login</mat-icon>Se reconnecter</button>
        </fx-vide>
      } @else if (auth.demandeRefusee()) {
        <fx-vide icone="block" message="Votre demande a été refusée : cette page n'est pas disponible.">
          <a mat-flat-button routerLink="/">Retour à l'accueil</a>
        </fx-vide>
      } @else if (auth.sansRole()) {
        <fx-vide icone="hourglass_top" message="Compte en attente : l'administrateur doit valider votre compte avant que vous puissiez accéder à cette page.">
          <a mat-flat-button routerLink="/restos">Voir les restaurants</a>
          <a mat-button routerLink="/">Accueil</a>
        </fx-vide>
      } @else {
        <fx-vide icone="check_circle" message="Votre compte est actif.">
          <a mat-flat-button routerLink="/">Retour à l'accueil</a>
        </fx-vide>
      }
    </div>
  `,
})
export class AccountPendingPage {
  protected readonly auth = inject(AuthService);
}
