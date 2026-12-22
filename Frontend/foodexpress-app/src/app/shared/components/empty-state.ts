import { Component, input } from '@angular/core';
import { MatIconModule } from '@angular/material/icon';

/** État vide : icône + message + actions éventuelles (ng-content) */
@Component({
  selector: 'fx-vide',
  imports: [MatIconModule],
  template: `
    <div class="vide">
      <mat-icon>{{ icone() }}</mat-icon>
      <p>{{ message() }}</p>
      <ng-content />
    </div>
  `,
  styles: `
    .vide {
      text-align: center;
      padding: 3rem 1rem;
      color: var(--fx-texte-2);
    }
    mat-icon {
      font-size: 64px;
      width: 64px;
      height: 64px;
      color: var(--fx-rouge);
      opacity: 0.7;
    }
    p { font-size: 1.05rem; margin: 0.8rem 0 1.2rem; }
  `,
})
export class EmptyState {
  readonly icone = input('inbox');
  readonly message = input('Aucun élément pour le moment');
}
