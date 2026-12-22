import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { EmptyState } from '../../shared/components/empty-state';

@Component({
  selector: 'fx-forbidden',
  imports: [RouterLink, MatButtonModule, EmptyState],
  template: `
    <div class="page">
      <fx-vide icone="lock" message="Accès interdit : cette page n'est pas disponible pour votre rôle.">
        <a mat-flat-button routerLink="/">Retour à l'accueil</a>
      </fx-vide>
    </div>
  `,
})
export class ForbiddenPage {}
