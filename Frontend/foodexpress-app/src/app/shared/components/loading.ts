import { Component, input } from '@angular/core';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';

/** Spinner de chargement centré */
@Component({
  selector: 'fx-chargement',
  imports: [MatProgressSpinnerModule],
  template: `
    <div class="chargement">
      <mat-spinner diameter="48" />
      <span>{{ message() }}</span>
    </div>
  `,
  styles: `
    .chargement {
      display: flex;
      flex-direction: column;
      align-items: center;
      gap: 1rem;
      padding: 3rem 1rem;
      color: var(--fx-texte-2);
    }
  `,
})
export class Loading {
  readonly message = input('Chargement…');
}
