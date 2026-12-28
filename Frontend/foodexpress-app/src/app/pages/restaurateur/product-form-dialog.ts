import { reduire } from '../../shared/image';
import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatSlideToggleModule } from '@angular/material/slide-toggle';
import { ProduitRequest, ProduitResponse } from '../../models';

export interface ProduitDialogData {
  restaurantId: number;
  produit: ProduitResponse | null;
}

/** Création / modification d'un produit (ProduitRequest) */
@Component({
  selector: 'fx-product-form',
  imports: [ReactiveFormsModule, MatDialogModule, MatButtonModule, MatFormFieldModule, MatIconModule, MatInputModule, MatSlideToggleModule],
  template: `
    <h2 mat-dialog-title>{{ data.produit ? 'Modifier le produit' : 'Nouveau produit' }}</h2>
    <mat-dialog-content>
      <form [formGroup]="form" class="formulaire">
        <mat-form-field appearance="outline">
          <mat-label>Nom</mat-label>
          <input matInput formControlName="nom" maxlength="100" />
          <mat-error>Le nom est obligatoire</mat-error>
        </mat-form-field>
        <div class="form-grille">
          <mat-form-field appearance="outline">
            <mat-label>Prix (DT)</mat-label>
            <input matInput type="number" step="0.001" min="0" formControlName="prix" />
            <mat-error>Prix positif obligatoire</mat-error>
          </mat-form-field>
          <mat-form-field appearance="outline">
            <mat-label>Quantité en stock</mat-label>
            <input matInput type="number" min="0" formControlName="quantite" />
            <mat-error>Quantité ≥ 0 obligatoire</mat-error>
          </mat-form-field>
        </div>
        <mat-form-field appearance="outline">
          <mat-label>Description</mat-label>
          <textarea matInput formControlName="description" rows="3"></textarea>
        </mat-form-field>
        <mat-slide-toggle formControlName="disponibilite">Disponible à la commande</mat-slide-toggle>
        @if (stockVide()) {
          <p class="rupture" role="status"><mat-icon>inventory_2</mat-icon>Stock à 0 : le produit sera en rupture de stock</p>
        }
        @if (!data.produit) {
          <label>Image (facultative) : <input type="file" accept="image/png,image/jpeg" (change)="choisirImage($event)" /></label>
        }
      </form>
    </mat-dialog-content>
    <mat-dialog-actions align="end">
      <button mat-button mat-dialog-close>Annuler</button>
      <button mat-flat-button (click)="valider()">{{ data.produit ? 'Enregistrer' : 'Créer' }}</button>
    </mat-dialog-actions>
  `,
  styles: `
    .rupture { display: flex; align-items: center; gap: 0.4rem; margin: 0.5rem 0 0; color: #fdba74; font-size: 0.85rem; }
    .rupture mat-icon { font-size: 18px; width: 18px; height: 18px; }
  `,
})
export class ProductFormDialog {
  protected readonly data = inject<ProduitDialogData>(MAT_DIALOG_DATA);
  private readonly ref = inject(MatDialogRef<ProductFormDialog, ProduitRequest>);

  private image = '';

  protected async choisirImage(e: Event): Promise<void> {
    const fichier = (e.target as HTMLInputElement).files?.[0];
    this.image = fichier ? await reduire(fichier) : '';
  }

  protected readonly form = inject(FormBuilder).nonNullable.group({
    nom: [this.data.produit?.nom ?? '', [Validators.required, Validators.maxLength(100)]],
    prix: [this.data.produit?.prix ?? 0, [Validators.required, Validators.min(0)]],
    quantite: [this.data.produit?.quantite ?? 0, [Validators.required, Validators.min(0)]],
    description: [this.data.produit?.description ?? ''],
    disponibilite: [this.data.produit?.disponibilite ?? true],
  });

  /** Stock à 0 : le backend force disponibilite=false (RUPTURE_DE_STOCK), l'interrupteur est désactivé */
  protected readonly stockVide = signal(false);
  private disponibiliteAvantRupture = this.form.controls.disponibilite.value;

  constructor() {
    const appliquer = (quantite: number | null) => {
      const vide = quantite !== null && `${quantite}` !== '' && Number(quantite) === 0;
      const toggle = this.form.controls.disponibilite;
      if (vide && !this.stockVide()) {
        this.disponibiliteAvantRupture = toggle.value;
        toggle.setValue(false);
        toggle.disable();
      } else if (!vide && this.stockVide()) {
        toggle.enable();
        toggle.setValue(this.disponibiliteAvantRupture);
      }
      this.stockVide.set(vide);
    };
    appliquer(this.form.controls.quantite.value);
    this.form.controls.quantite.valueChanges.subscribe(appliquer);
  }

  protected valider(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const v = this.form.getRawValue();
    this.ref.close({ ...v, description: v.description || null, restaurantId: this.data.restaurantId, ...(this.image ? { image: this.image } : {}) });
  }
}
