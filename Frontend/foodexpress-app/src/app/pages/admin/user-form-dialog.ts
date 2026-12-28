import { Component, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { AdminUserRequest, Role, StatutUtilisateur, UserResponse } from '../../models';
import { LibellePipe } from '../../shared/pipes/libelle.pipe';

const ROLES: Role[] = ['CLIENT', 'RESTAURATEUR', 'LIVREUR', 'ADMIN'];
const STATUTS: StatutUtilisateur[] = ['ACTIF', 'BLOQUE'];

/** ADMIN : modification d'un utilisateur (AdminUserRequest complet) */
@Component({
  selector: 'fx-user-form',
  imports: [ReactiveFormsModule, MatDialogModule, MatButtonModule, MatFormFieldModule, MatInputModule, MatSelectModule, LibellePipe],
  template: `
    <h2 mat-dialog-title>Modifier l'utilisateur n° {{ data.iduser }}</h2>
    <mat-dialog-content>
      <form [formGroup]="form" class="formulaire">
        <div class="form-grille">
          <mat-form-field appearance="outline">
            <mat-label>Prénom</mat-label>
            <input matInput formControlName="prenom" />
          </mat-form-field>
          <mat-form-field appearance="outline">
            <mat-label>Nom</mat-label>
            <input matInput formControlName="nom" />
          </mat-form-field>
        </div>
        <div class="form-grille">
          <mat-form-field appearance="outline">
            <mat-label>Email</mat-label>
            <input matInput type="email" formControlName="email" />
            <mat-error>Email invalide</mat-error>
          </mat-form-field>
          <mat-form-field appearance="outline">
            <mat-label>Téléphone</mat-label>
            <input matInput formControlName="telephone" maxlength="8" />
            <mat-error>8 chiffres commençant par 2, 5 ou 9</mat-error>
          </mat-form-field>
        </div>
        <div class="form-grille">
          <mat-form-field appearance="outline">
            <mat-label>Rôle</mat-label>
            <mat-select formControlName="role">
              @for (r of roles; track r) {
                <mat-option [value]="r">{{ r | libelle }}</mat-option>
              }
            </mat-select>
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
        <p class="texte-gris note">Le rôle modifié ici est celui du profil user-service ; les droits d'accès viennent des rôles Keycloak.</p>
      </form>
    </mat-dialog-content>
    <mat-dialog-actions align="end">
      <button mat-button mat-dialog-close>Annuler</button>
      <button mat-flat-button (click)="valider()">Enregistrer</button>
    </mat-dialog-actions>
  `,
  styles: `
    .note { font-size: 0.8rem; margin: 0; }
  `,
})
export class UserFormDialog {
  protected readonly data = inject<UserResponse>(MAT_DIALOG_DATA);
  private readonly ref = inject(MatDialogRef<UserFormDialog, AdminUserRequest>);
  protected readonly roles = ROLES;
  protected readonly statuts = STATUTS;

  protected readonly form = inject(FormBuilder).nonNullable.group({
    prenom: [this.data.prenom ?? ''],
    nom: [this.data.nom ?? ''],
    email: [this.data.email ?? '', Validators.email],
    telephone: [this.data.telephone ?? '', [Validators.required, Validators.pattern(/^[259]\d{7}$/)]],
    role: [this.data.role ?? ('CLIENT' as Role), Validators.required],
    statut: [this.data.statut ?? ('ACTIF' as StatutUtilisateur), Validators.required],
  });

  protected valider(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const v = this.form.getRawValue();
    this.ref.close({
      nom: v.nom || null,
      prenom: v.prenom || null,
      email: v.email || null,
      telephone: v.telephone || null,
      role: v.role,
      statut: v.statut,
    });
  }
}
