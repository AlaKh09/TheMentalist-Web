import { Component, inject } from '@angular/core';
import { FormControl, ReactiveFormsModule, Validators } from '@angular/forms';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';

export interface MotifData {
  titre: string;
  libelle?: string;
  valeur?: string;
  confirmer?: string;
}

/** Saisie d'un motif (annulation) : renvoie le texte ou undefined */
@Component({
  selector: 'fx-motif',
  imports: [MatDialogModule, MatButtonModule, MatFormFieldModule, MatInputModule, ReactiveFormsModule],
  template: `
    <h2 mat-dialog-title>{{ data.titre }}</h2>
    <mat-dialog-content>
      <mat-form-field appearance="outline" class="pleine-largeur">
        <mat-label>{{ data.libelle ?? 'Motif' }}</mat-label>
        <textarea matInput [formControl]="motif" rows="3" maxlength="255" cdkFocusInitial></textarea>
        @if (motif.hasError('required') && motif.touched) {
          <mat-error>Le motif est obligatoire</mat-error>
        }
      </mat-form-field>
    </mat-dialog-content>
    <mat-dialog-actions align="end">
      <button mat-button mat-dialog-close>Fermer</button>
      <button mat-flat-button class="btn-danger" (click)="valider()">{{ data.confirmer ?? 'Valider' }}</button>
    </mat-dialog-actions>
  `,
  styles: `.pleine-largeur { width: min(420px, 75vw); }`,
})
export class MotifDialog {
  protected readonly data = inject<MotifData>(MAT_DIALOG_DATA);
  private readonly ref = inject(MatDialogRef<MotifDialog, string>);
  protected readonly motif = new FormControl(this.data.valeur ?? '', {
    nonNullable: true,
    validators: [Validators.required, Validators.pattern(/\S/)],
  });

  protected valider(): void {
    if (this.motif.invalid) {
      this.motif.markAsTouched();
      return;
    }
    this.ref.close(this.motif.value.trim());
  }
}
