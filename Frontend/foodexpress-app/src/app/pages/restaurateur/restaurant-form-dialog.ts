import { LocationPicker, locationControl } from '../../shared/components/location-picker';
import { Component, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { TextFieldModule } from '@angular/cdk/text-field';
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
  imports: [LocationPicker, ReactiveFormsModule, TextFieldModule, MatDialogModule, MatButtonModule, MatFormFieldModule, MatInputModule, MatSelectModule, LibellePipe],
  template: `
    <h2 mat-dialog-title>{{ restaurant ? 'Modifier le restaurant' : 'Nouveau restaurant' }}</h2>
    <mat-dialog-content>
      <form [formGroup]="form" class="formulaire">
        <mat-form-field appearance="outline">
          <mat-label>Nom</mat-label>
          <input matInput formControlName="nom" maxlength="100" />
          <mat-error>Nom obligatoire (100 caractères max.)</mat-error>
        </mat-form-field>
        <div class="form-grille">
          <mat-form-field appearance="outline">
            <mat-label>Email</mat-label>
            <input matInput type="email" formControlName="email" />
            <mat-error>Email valide obligatoire</mat-error>
          </mat-form-field>
          <mat-form-field appearance="outline">
            <mat-label>Téléphone</mat-label>
            <input matInput formControlName="telephone" maxlength="8" />
            <mat-error>8 chiffres commençant par 2, 5 ou 9</mat-error>
            <mat-error>Le téléphone est obligatoire</mat-error>
          </mat-form-field>
        </div>
        <mat-form-field appearance="outline">
          <mat-label>Adresse</mat-label>
          <input matInput formControlName="adresse" />
          <mat-error>L'adresse est obligatoire</mat-error>
        </mat-form-field>
        <fx-location-picker [control]="form.controls.position" label="Emplacement du restaurant" />
        <mat-form-field appearance="outline">
          <mat-label>Description</mat-label>
          <textarea matInput formControlName="description" rows="3"></textarea>
        </mat-form-field>

        @if (data.admin) {
          <div class="form-grille">
            <!-- dynamic : l'aide peut passer sur deux lignes sans chevaucher le champ suivant -->
            <mat-form-field appearance="outline" subscriptSizing="dynamic" class="avec-aide">
              <mat-label>Propriétaire</mat-label>
              @if (proprietaires.length) {
                <mat-select formControlName="partenaireId">
                  @for (u of proprietaires; track u.iduser) {
                    <mat-option [value]="u.iduser">{{ libelleUtilisateur(u) }}</mat-option>
                  }
                </mat-select>
              } @else {
                <!-- Aucun RESTAURATEUR : message à la place d'une liste vide -->
                <textarea matInput readonly cdkTextareaAutosize class="aucun" [value]="messageAucun"></textarea>
              }
              @if (proprietaires.length) {
                <mat-hint>Compte restaurateur qui gère ce restaurant</mat-hint>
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
    .note { font-size: 0.85rem; }
    .aucun { color: var(--fx-rose); resize: none; }
  `,
})
export class RestaurantFormDialog {
  protected readonly data = inject<RestaurantDialogData>(MAT_DIALOG_DATA);
  private readonly ref = inject(MatDialogRef<RestaurantFormDialog, RestaurantRequest>);
  protected readonly restaurant = this.data.restaurant;
  protected readonly statuts = STATUTS;
  protected readonly messageAucun =
    "Aucun restaurateur : modifiez le rôle d'un utilisateur dans Gestion → Utilisateurs";

  /** Utilisateurs RESTAURATEUR, plus le propriétaire actuel s'il n'a pas ce rôle (pour garder la valeur) */
  protected readonly proprietaires: UserResponse[] = (this.data.utilisateurs ?? []).filter(
    (u) => u.role === 'RESTAURATEUR' || u.iduser === this.restaurant?.partenaireId,
  );

  protected libelleUtilisateur(u: UserResponse): string {
    const nom = `${u.prenom ?? ''} ${u.nom ?? ''}`.trim() || `Utilisateur n° ${u.iduser}`;
    return u.email ? `${nom} (${u.email})` : nom;
  }

  protected readonly form = inject(FormBuilder).group({
    nom: [this.restaurant?.nom ?? '', [Validators.required, Validators.maxLength(100)]],
    email: [this.restaurant?.email ?? '', [Validators.required, Validators.email]],
    telephone: [this.restaurant?.telephone ?? '', [Validators.required, Validators.pattern(/^[259]\d{7}$/)]],
    position: locationControl(this.restaurant?.latitude, this.restaurant?.longitude),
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
      latitude: v.position!.lat,
      longitude: v.position!.lng,
      description: v.description || null,
      // Ignorés par le backend pour un restaurateur
      partenaireId: this.data.admin ? Number(v.partenaireId) : (this.restaurant?.partenaireId ?? null),
      statut: this.data.admin ? v.statut : null,
    });
  }
}
