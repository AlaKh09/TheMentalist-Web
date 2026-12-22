import { Component, inject } from '@angular/core';
import { MAT_DIALOG_DATA, MatDialogModule } from '@angular/material/dialog';
import { MatButtonModule } from '@angular/material/button';

export interface ConfirmationData {
  titre: string;
  message: string;
  confirmer?: string;
  danger?: boolean;
}

/** Dialogue de confirmation : renvoie true si confirmé */
@Component({
  selector: 'fx-confirmation',
  imports: [MatDialogModule, MatButtonModule],
  template: `
    <h2 mat-dialog-title>{{ data.titre }}</h2>
    <mat-dialog-content>{{ data.message }}</mat-dialog-content>
    <mat-dialog-actions align="end">
      <button mat-button mat-dialog-close>Annuler</button>
      <button mat-flat-button [class.btn-danger]="data.danger" [mat-dialog-close]="true">
        {{ data.confirmer ?? 'Confirmer' }}
      </button>
    </mat-dialog-actions>
  `,
})
export class ConfirmDialog {
  protected readonly data = inject<ConfirmationData>(MAT_DIALOG_DATA);
}
