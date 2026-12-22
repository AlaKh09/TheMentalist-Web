import { Component, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatButtonModule } from '@angular/material/button';
import { MatButtonToggleModule } from '@angular/material/button-toggle';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { AjustementRequest, PortefeuilleResponse, RetraitRequest } from '../../models';
import { PrixPipe } from '../../shared/pipes/prix.pipe';

export type TypeOperation = 'ajustement' | 'retrait';

export interface OperationDialogData {
  type: TypeOperation;
  portefeuille: PortefeuilleResponse;
}

export type OperationResultat =
  | { type: 'ajustement'; requete: AjustementRequest }
  | { type: 'retrait'; requete: RetraitRequest };

/** ADMIN : ajustement (crédit / débit avec motif) ou retrait sur le portefeuille d'un livreur */
@Component({
  selector: 'fx-wallet-operation',
  imports: [ReactiveFormsModule, MatDialogModule, MatButtonModule, MatButtonToggleModule, MatFormFieldModule, MatInputModule, PrixPipe],
  template: `
    <h2 mat-dialog-title>
      {{ ajustement ? 'Ajustement' : 'Retrait' }} — livreur n° {{ data.portefeuille.livreurId }}
    </h2>
    <mat-dialog-content>
      <p class="texte-gris">Solde actuel : <span class="prix">{{ data.portefeuille.solde | prix }}</span></p>
      <form [formGroup]="form">
        @if (ajustement) {
          <mat-button-toggle-group formControlName="sens" class="sens" aria-label="Sens de l'ajustement">
            <mat-button-toggle value="credit">Crédit (+)</mat-button-toggle>
            <mat-button-toggle value="debit">Débit (−)</mat-button-toggle>
          </mat-button-toggle-group>
        }
        <mat-form-field appearance="outline">
          <mat-label>Montant (DT)</mat-label>
          <input matInput type="number" min="0.001" step="0.001" formControlName="montant" />
          @if (form.controls.montant.hasError('max')) {
            <mat-error>Supérieur au solde ({{ data.portefeuille.solde | prix }})</mat-error>
          } @else {
            <mat-error>Montant positif obligatoire</mat-error>
          }
        </mat-form-field>
        <mat-form-field appearance="outline">
          <mat-label>{{ ajustement ? 'Motif' : 'Description' }}</mat-label>
          <textarea matInput formControlName="texte" rows="2" maxlength="255"></textarea>
          <mat-error>Le motif est obligatoire</mat-error>
        </mat-form-field>
      </form>
    </mat-dialog-content>
    <mat-dialog-actions align="end">
      <button mat-button mat-dialog-close>Annuler</button>
      <button mat-flat-button (click)="valider()">Valider</button>
    </mat-dialog-actions>
  `,
  styles: `.sens { margin-bottom: 1rem; align-self: flex-start; }`,
})
export class WalletOperationDialog {
  protected readonly data = inject<OperationDialogData>(MAT_DIALOG_DATA);
  private readonly ref = inject(MatDialogRef<WalletOperationDialog, OperationResultat>);
  protected readonly ajustement = this.data.type === 'ajustement';

  protected readonly form = inject(FormBuilder).group({
    sens: ['credit' as 'credit' | 'debit'],
    montant: [null as number | null, [Validators.required, Validators.min(0.001)]],
    texte: ['', this.ajustement ? Validators.required : []],
  });

  constructor() {
    // Retrait, ou débit : pas plus que le solde (le backend refuse aussi un solde négatif)
    const plafonner = () => {
      const max = !this.ajustement || this.form.controls.sens.value === 'debit' ? [Validators.max(this.data.portefeuille.solde)] : [];
      this.form.controls.montant.setValidators([Validators.required, Validators.min(0.001), ...max]);
      this.form.controls.montant.updateValueAndValidity();
    };
    plafonner();
    this.form.controls.sens.valueChanges.subscribe(plafonner);
  }

  protected valider(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const v = this.form.getRawValue();
    const montant = Number(v.montant);
    if (this.ajustement) {
      this.ref.close({ type: 'ajustement', requete: { montant: v.sens === 'debit' ? -montant : montant, motif: v.texte!.trim() } });
    } else {
      this.ref.close({ type: 'retrait', requete: { montant, description: v.texte?.trim() || null } });
    }
  }
}
