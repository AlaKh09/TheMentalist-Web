import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { EmptyState } from '../../shared/components/empty-state';

@Component({
  selector: 'fx-not-found',
  imports: [RouterLink, MatButtonModule, EmptyState],
  template: `
    <div class="page">
      <fx-vide icone="wrong_location" message="Oups, cette page est introuvable.">
        <a mat-flat-button routerLink="/">Retour à l'accueil</a>
      </fx-vide>
    </div>
  `,
})
export class NotFoundPage {}
