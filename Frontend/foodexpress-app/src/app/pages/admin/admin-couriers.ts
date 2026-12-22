import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { MAT_DIALOG_DATA, MatDialog, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { MatSlideToggleModule } from '@angular/material/slide-toggle';
import { MatTooltipModule } from '@angular/material/tooltip';
import { catchError, firstValueFrom, of } from 'rxjs';
import { NotificationService } from '../../core/notification.service';
import { Livreur, LivreurRequest, TYPES_VEHICULE, UserResponse } from '../../models';
import { LivraisonService } from '../../services/livraison.service';
import { UserService } from '../../services/user.service';
import { ConfirmDialog } from '../../shared/components/confirm-dialog';
import { Colonne, DataTable } from '../../shared/components/data-table';
import { Loading } from '../../shared/components/loading';
import { LibellePipe } from '../../shared/pipes/libelle.pipe';

interface LivreurDialogData {
  livreur: Livreur | null;
  utilisateurs: UserResponse[];
}

/** Création / modification d'un livreur (entité Livreur de livraison-service) */
@Component({
  selector: 'fx-livreur-form',
  imports: [ReactiveFormsModule, MatDialogModule, MatButtonModule, MatFormFieldModule, MatInputModule, MatSelectModule, MatSlideToggleModule, LibellePipe],
  template: `
    <h2 mat-dialog-title>{{ data.livreur ? 'Modifier le livreur n° ' + data.livreur.id : 'Nouveau livreur' }}</h2>
    <mat-dialog-content>
      <form [formGroup]="form" class="formulaire">
        <mat-form-field appearance="outline">
          <mat-label>Compte utilisateur (clientid)</mat-label>
          @if (data.utilisateurs.length) {
            <mat-select formControlName="clientid">
              @for (u of data.utilisateurs; track u.iduser) {
                <mat-option [value]="u.iduser">n° {{ u.iduser }} — {{ u.prenom }} {{ u.nom }} ({{ u.email }})</mat-option>
              }
            </mat-select>
          } @else {
            <input matInput type="number" formControlName="clientid" />
          }
          <mat-error>Le compte est obligatoire</mat-error>
        </mat-form-field>
        <mat-form-field appearance="outline">
          <mat-label>Véhicule</mat-label>
          <mat-select formControlName="typeVehicule">
            @for (t of types; track t) {
              <mat-option [value]="t">{{ t | libelle }}</mat-option>
            }
          </mat-select>
        </mat-form-field>
        <div class="form-grille">
          <mat-form-field appearance="outline">
            <mat-label>Latitude</mat-label>
            <input matInput type="number" formControlName="latitude" />
          </mat-form-field>
          <mat-form-field appearance="outline">
            <mat-label>Longitude</mat-label>
            <input matInput type="number" formControlName="longitude" />
          </mat-form-field>
        </div>
        <mat-slide-toggle formControlName="disponible">Disponible</mat-slide-toggle>
      </form>
    </mat-dialog-content>
    <mat-dialog-actions align="end">
      <button mat-button mat-dialog-close>Annuler</button>
      <button mat-flat-button (click)="valider()">{{ data.livreur ? 'Enregistrer' : 'Créer' }}</button>
    </mat-dialog-actions>
  `,
  styles: `.formulaire { display: flex; flex-direction: column; min-width: min(480px, 80vw); padding-top: 0.5rem; }`,
})
export class LivreurFormDialog {
  protected readonly data = inject<LivreurDialogData>(MAT_DIALOG_DATA);
  private readonly ref = inject(MatDialogRef<LivreurFormDialog, LivreurRequest>);
  protected readonly types = TYPES_VEHICULE;
  private readonly l = this.data.livreur;

  protected readonly form = inject(FormBuilder).group({
    clientid: [this.l?.clientid ?? null, Validators.required],
    typeVehicule: [this.l?.typeVehicule ?? 'MOTO', Validators.required],
    latitude: [this.l?.latitude ?? 36.8065],
    longitude: [this.l?.longitude ?? 10.1815],
    disponible: [this.l?.disponible ?? true],
  });

  protected valider(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const v = this.form.getRawValue();
    this.ref.close({
      clientid: Number(v.clientid),
      typeVehicule: v.typeVehicule!,
      latitude: Number(v.latitude ?? 0),
      longitude: Number(v.longitude ?? 0),
      disponible: !!v.disponible,
    });
  }
}

/** ADMIN : liste, création, modification, suppression des livreurs */
@Component({
  selector: 'fx-admin-couriers',
  imports: [RouterLink, MatButtonModule, MatIconModule, MatTooltipModule, DataTable, Loading],
  template: `
    <div class="page">
      <div class="page-titre">
        <div>
          <h1><mat-icon>badge</mat-icon>Livreurs</h1>
          <p>Un livreur est relié à un compte utilisateur par son clientid</p>
        </div>
        <button mat-flat-button (click)="ouvrir()"><mat-icon>add</mat-icon>Nouveau livreur</button>
      </div>
      @if (chargement()) {
        <fx-chargement />
      } @else {
        <div class="carte">
          <fx-table [colonnes]="colonnes" [donnees]="lignes()" [actions]="actions" messageVide="Aucun livreur" />
        </div>
      }
      <ng-template #actions let-l>
        <a mat-icon-button routerLink="/admin/portefeuilles" [queryParams]="{ livreur: l.id }" matTooltip="Portefeuille">
          <mat-icon>account_balance_wallet</mat-icon>
        </a>
        <button mat-icon-button (click)="ouvrir(l)" matTooltip="Modifier"><mat-icon>edit</mat-icon></button>
        <button mat-icon-button (click)="supprimer(l)" matTooltip="Supprimer"><mat-icon>delete</mat-icon></button>
      </ng-template>
    </div>
  `,
})
export class AdminCouriersPage {
  private readonly livraisonService = inject(LivraisonService);
  private readonly userService = inject(UserService);
  private readonly notification = inject(NotificationService);
  private readonly dialog = inject(MatDialog);

  protected readonly colonnes: Colonne[] = [
    { cle: 'id', libelle: 'N°' },
    { cle: 'compte', libelle: 'Compte' },
    { cle: 'typeVehicule', libelle: 'Véhicule', type: 'enum' },
    { cle: 'dispo', libelle: 'Disponible' },
    { cle: 'position', libelle: 'Position' },
  ];
  protected readonly chargement = signal(true);
  private readonly livreurs = signal<Livreur[]>([]);
  private utilisateurs: UserResponse[] = [];
  protected readonly lignes = signal<(Livreur & { compte: string; dispo: string; position: string })[]>([]);

  constructor() {
    void this.charger();
  }

  protected ouvrir(livreur?: Livreur): void {
    this.dialog
      .open(LivreurFormDialog, { data: { livreur: livreur ?? null, utilisateurs: this.utilisateurs } })
      .afterClosed()
      .subscribe((req?: LivreurRequest) => {
        if (!req) return;
        const appel = livreur ? this.livraisonService.modifierLivreur(livreur.id, req) : this.livraisonService.creerLivreur(req);
        appel.subscribe(() => {
          this.notification.succes(livreur ? 'Livreur modifié' : 'Livreur créé');
          void this.charger();
        });
      });
  }

  protected supprimer(l: Livreur): void {
    this.dialog
      .open(ConfirmDialog, {
        data: { titre: 'Supprimer le livreur', message: `Supprimer le livreur n° ${l.id} ?`, confirmer: 'Supprimer', danger: true },
      })
      .afterClosed()
      .subscribe((ok) => {
        if (!ok) return;
        this.livraisonService.supprimerLivreur(l.id).subscribe(() => {
          this.notification.succes('Livreur supprimé');
          void this.charger();
        });
      });
  }

  private async charger(): Promise<void> {
    try {
      const [livreurs, utilisateurs] = await Promise.all([
        firstValueFrom(this.livraisonService.livreurs()),
        firstValueFrom(this.userService.lister().pipe(catchError(() => of([] as UserResponse[])))),
      ]);
      this.utilisateurs = utilisateurs;
      this.livreurs.set(livreurs);
      const noms = new Map(utilisateurs.map((u) => [u.iduser, `${u.prenom ?? ''} ${u.nom ?? ''}`.trim() || (u.email ?? '')]));
      this.lignes.set(
        livreurs.map((l) => ({
          ...l,
          compte: l.clientid != null ? `n° ${l.clientid} ${noms.get(l.clientid) ?? ''}`.trim() : '—',
          dispo: l.disponible ? 'Oui' : 'Non',
          position: `${l.latitude ?? '—'}, ${l.longitude ?? '—'}`,
        })),
      );
    } finally {
      this.chargement.set(false);
    }
  }
}
