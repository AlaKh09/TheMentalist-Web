import { Component, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { RestaurantRequest, RestaurantResponse, StatutRestaurant, UserResponse } from '../../models';
import { LibellePipe } from '../../shared/pipes/libelle.pipe';

export interface RestaurantDialogData {
  restaurant: RestaurantResponse | null;
  /** ADMIN : choix du propriétaire (partenaireId, obligatoire à la création) et du statut */
  admin?: boolean;
  utilisateurs?: UserResponse[];
}

const STATUTS: StatutRestaurant[] = ['EN_ATTENTE_VALIDATION', 'OUVERT', 'FERME'];

/** Création / modification d'un restaurant (RestaurantRequest) */
@Component({
  selector: 'fx-restaurant-form',
  imports: [ReactiveFormsModule, MatDialogModule, MatButtonModule, MatFormFieldModule, MatInputModule, MatSelectModule, LibellePipe],
  template: `
    <h2 mat-dialog-title>{{ restaurant ? 'Modifier le restaurant' : 'Nouveau restaurant' }}</h2>
    <mat-dialog-content>
      <form [formGroup]="form" class="formulaire">
        <mat-form-field appearance="outline">
          <mat-label>Nom</mat-label>
          <input matInput formControlName="nom" maxlength="100" />
          <mat-error>Le nom est obligatoire (100 caractères max.)</mat-error>
        </mat-form-field>
        <div class="form-grille">
          <mat-form-field appearance="outline">
            <mat-label>Email</mat-label>
            <input matInput type="email" formControlName="email" />
            <mat-error>Email valide obligatoire</mat-error>
          </mat-form-field>
          <mat-form-field appearance="outline">
            <mat-label>Téléphone</mat-label>
            <input matInput formControlName="telephone" />
            <mat-error>Le téléphone est obligatoire</mat-error>
          </mat-form-field>
        </div>
        <mat-form-field appearance="outline">
          <mat-label>Adresse</mat-label>
          <input matInput formControlName="adresse" />
          <mat-error>L'adresse est obligatoire</mat-error>
        </mat-form-field>
        <mat-form-field appearance="outline">
          <mat-label>Description</mat-label>
          <textarea matInput formControlName="description" rows="3"></textarea>
        </mat-form-field>

        @if (data.admin) {
          <div class="form-grille">
            <mat-form-field appearance="outline">
              <mat-label>Propriétaire (partenaire)</mat-label>
              @if (data.utilisateurs?.length) {
                <mat-select formControlName="partenaireId">
                  @for (u of data.utilisateurs; track u.iduser) {
                    <mat-option [value]="u.iduser">n° {{ u.iduser }} — {{ u.prenom }} {{ u.nom }} ({{ u.email }})</mat-option>
                  }
                </mat-select>
              } @else {
                <input matInput type="number" formControlName="partenaireId" />
              }
              <mat-error>Le propriétaire est obligatoire</mat-error>
            </mat-form-field>
            <mat-form-field appearance="outline">
              <mat-label>Statut</mat-label>
              <mat-select formControlName="statut">
                @for (s of statuts; track s) {
                  <mat-option [value]="s">{{ s | libelle }}</mat-option>
                }
              </mat-select>
            </mat-form-field>
          </div>
        }
      </form>
      @if (!restaurant && !data.admin) {
        <p class="texte-gris note">Votre restaurant sera créé « En attente de validation » jusqu'à sa validation par un administrateur.</p>
      }
    </mat-dialog-content>
    <mat-dialog-actions align="end">
      <button mat-button mat-dialog-close>Annuler</button>
      <button mat-flat-button (click)="valider()">{{ restaurant ? 'Enregistrer' : 'Créer' }}</button>
    </mat-dialog-actions>
  `,
  styles: `
    .formulaire { display: flex; flex-direction: column; min-width: min(560px, 80vw); padding-top: 0.5rem; }
    .note { font-size: 0.85rem; }
  `,
})
export class RestaurantFormDialog {
  protected readonly data = inject<RestaurantDialogData>(MAT_DIALOG_DATA);
  private readonly ref = inject(MatDialogRef<RestaurantFormDialog, RestaurantRequest>);
  protected readonly restaurant = this.data.restaurant;
  protected readonly statuts = STATUTS;

  protected readonly form = inject(FormBuilder).group({
    nom: [this.restaurant?.nom ?? '', [Validators.required, Validators.maxLength(100)]],
    email: [this.restaurant?.email ?? '', [Validators.required, Validators.email]],
    telephone: [this.restaurant?.telephone ?? '', Validators.required],
    adresse: [this.restaurant?.adresse ?? '', Validators.required],
    description: [this.restaurant?.description ?? ''],
    partenaireId: [this.restaurant?.partenaireId ?? null, this.data.admin ? Validators.required : []],
    statut: [(this.restaurant?.statut ?? 'OUVERT') as StatutRestaurant],
  });

  protected valider(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const v = this.form.getRawValue();
    this.ref.close({
      nom: v.nom!,
      email: v.email!,
      telephone: v.telephone!,
      adresse: v.adresse!,
      description: v.description || null,
      // Ignorés par le backend pour un restaurateur
      partenaireId: this.data.admin ? Number(v.partenaireId) : (this.restaurant?.partenaireId ?? null),
      statut: this.data.admin ? v.statut : null,
    });
  }
}
