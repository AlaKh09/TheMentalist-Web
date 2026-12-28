import { ImageFx } from '../../shared/image';
import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { firstValueFrom } from 'rxjs';
import { AuthService } from '../../core/auth/auth.service';
import { NotificationService } from '../../core/notification.service';
import { Adresse, UserResponse } from '../../models';
import { UserService } from '../../services/user.service';
import { EmptyState } from '../../shared/components/empty-state';
import { Loading } from '../../shared/components/loading';
import { StatusBadge } from '../../shared/components/status-badge';
import { LibellePipe } from '../../shared/pipes/libelle.pipe';

/** Mon profil (/api/User/me) et mes adresses (/api/Adresse) */
@Component({
  selector: 'fx-profile',
  imports: [ImageFx, 
    ReactiveFormsModule,
    MatButtonModule,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
    Loading,
    EmptyState,
    StatusBadge,
    LibellePipe,
  ],
  template: `
    <div class="page">
      <div class="page-titre">
        <h1><mat-icon>person</mat-icon>Mon profil</h1>
      </div>

      @if (chargement()) {
        <fx-chargement />
      } @else if (profil(); as p) {
        <div class="disposition">
          <section class="carte">
            <div class="identite">
              @if (p.role === 'LIVREUR') {
                <fx-image url="/api/livreurs/me/photo" [modifiable]="true" [taille]="88" />
              } @else {
                <div class="avatar">{{ initiales(p) }}</div>
              }
              <div>
                <h2>{{ p.prenom }} {{ p.nom }}</h2>
                <p class="texte-gris">{{ p.email }}</p>
                <div class="ligne-actions">
                  <span class="role">{{ p.role | libelle }}</span>
                  <fx-statut [statut]="p.statut" />
                  <span class="texte-gris petit">Identifiant n° {{ p.iduser }}</span>
                </div>
              </div>
            </div>

            <form [formGroup]="form" (ngSubmit)="enregistrer()">
              <div class="form-grille">
                <mat-form-field appearance="outline">
                  <mat-label>Prénom</mat-label>
                  <input matInput formControlName="prenom" />
                  <mat-error>Le prénom est obligatoire</mat-error>
                </mat-form-field>
                <mat-form-field appearance="outline">
                  <mat-label>Nom</mat-label>
                  <input matInput formControlName="nom" />
                  <mat-error>Le nom est obligatoire</mat-error>
                </mat-form-field>
                <mat-form-field appearance="outline">
                  <mat-label>Téléphone</mat-label>
                  <input matInput formControlName="telephone" />
                  <mat-error>8 chiffres commençant par 2, 5 ou 9</mat-error>
                </mat-form-field>
              </div>
              <button mat-flat-button type="submit" [disabled]="form.invalid || form.pristine || envoi()">
                <mat-icon>save</mat-icon>Enregistrer
              </button>
            </form>
          </section>

          <section class="carte">
            <h2><mat-icon class="ic">home_pin</mat-icon>Mes adresses</h2>
            @if (adressesIndisponibles()) {
              <p class="alerte">
                La liste des adresses ne répond pas (GET /api/Adresse/afficheradressetout). Vous pouvez quand même en ajouter une.
              </p>
            }
            @for (a of adresses(); track a.idadr) {
              <div class="adresse">
                <mat-icon>place</mat-icon>
                <div>
                  <strong>{{ a.rue }}</strong><br />
                  <span class="texte-gris">{{ a.ville }}</span>
                  @if (a.lienMaps) {
                    · <a [href]="a.lienMaps" target="_blank" rel="noopener">Voir sur la carte</a>
                  }
                </div>
                <button mat-icon-button (click)="supprimerAdresse(a)" aria-label="Supprimer"><mat-icon>delete</mat-icon></button>
              </div>
            } @empty {
              @if (!adressesIndisponibles()) {
                <fx-vide icone="add_location_alt" message="Aucune adresse enregistrée" />
              }
            }

            <form [formGroup]="adresseForm" (ngSubmit)="ajouterAdresse(p)" class="ajout">
              <h3>Ajouter une adresse</h3>
              <div class="form-grille">
                <mat-form-field appearance="outline">
                  <mat-label>Rue</mat-label>
                  <input matInput formControlName="rue" />
                </mat-form-field>
                <mat-form-field appearance="outline">
                  <mat-label>Ville</mat-label>
                  <input matInput formControlName="ville" />
                </mat-form-field>
              </div>
              <mat-form-field appearance="outline" class="pleine-largeur">
                <mat-label>Lien Google Maps (facultatif)</mat-label>
                <input matInput formControlName="lienMaps" />
              </mat-form-field>
              <button mat-stroked-button type="submit" [disabled]="adresseForm.invalid || envoi()">
                <mat-icon>check</mat-icon>Confirmer l’ajout
              </button>
            </form>
          </section>
        </div>
      } @else {
        <fx-vide icone="cloud_off" message="Impossible de charger votre profil (user-service indisponible)" />
      }
    </div>
  `,
  styles: `
    .disposition { display: grid; grid-template-columns: 1fr 1fr; gap: 1.25rem; align-items: start; }
    @media (max-width: 900px) { .disposition { grid-template-columns: 1fr; } }
    .identite { display: flex; gap: 1rem; align-items: center; margin-bottom: 1.5rem; }
    .identite h2 { margin: 0; }
    .identite p { margin: 0.2rem 0 0.5rem; }
    .avatar {
      width: 72px;
      height: 72px;
      border-radius: 50%;
      background: var(--fx-rouge);
      color: #fff;
      display: grid;
      place-items: center;
      font-size: 1.6rem;
      font-weight: 700;
      flex-shrink: 0;
    }
    .role {
      background: rgba(231, 0, 19, 0.18);
      color: var(--fx-rose);
      border-radius: 999px;
      padding: 0.1rem 0.7rem;
      font-size: 0.8rem;
      font-weight: 600;
    }
    .petit { font-size: 0.8rem; }
    h2 { display: flex; align-items: center; gap: 0.4rem; font-size: 1.15rem; }
    .ic { color: var(--fx-rouge); }
    .adresse { display: flex; gap: 0.6rem; align-items: center; padding: 0.6rem 0; border-bottom: 1px solid var(--fx-bordure); }
    .adresse > div { flex: 1; }
    .adresse > mat-icon { color: var(--fx-rouge); }
    .ajout { margin-top: 1.5rem; }
    .ajout h3 { font-size: 1rem; }
    .alerte { font-size: 0.85rem; }
  `,
})
export class ProfilePage {
  private readonly auth = inject(AuthService);
  private readonly userService = inject(UserService);
  private readonly notification = inject(NotificationService);
  private readonly fb = inject(FormBuilder).nonNullable;

  protected readonly chargement = signal(true);
  protected readonly envoi = signal(false);
  protected readonly profil = signal<UserResponse | null>(null);
  protected readonly adresses = signal<Adresse[]>([]);
  protected readonly adressesIndisponibles = signal(false);

  protected readonly form = this.fb.group({
    prenom: ['', Validators.required],
    nom: ['', Validators.required],
    telephone: ['', [Validators.required, Validators.pattern(/^[259]\d{7}$/)]],
  });

  protected readonly adresseForm = this.fb.group({
    rue: ['', Validators.required],
    ville: ['', Validators.required],
    lienMaps: [''],
  });

  constructor() {
    void this.charger();
  }

  protected initiales(p: UserResponse): string {
    return `${p.prenom?.[0] ?? ''}${p.nom?.[0] ?? ''}`.toUpperCase() || '?';
  }

  protected async enregistrer(): Promise<void> {
    this.envoi.set(true);
    try {
      const p = await firstValueFrom(this.userService.modifierMoi(this.form.getRawValue()));
      this.profil.set(p);
      this.auth.profil.set(p);
      this.form.markAsPristine();
      this.notification.succes('Profil mis à jour');
    } catch {
      // message affiché par l'intercepteur
    } finally {
      this.envoi.set(false);
    }
  }

  protected async ajouterAdresse(p: UserResponse): Promise<void> {
    const { rue, ville, lienMaps } = this.adresseForm.getRawValue();
    this.envoi.set(true);
    try {
      await firstValueFrom(
        this.userService.ajouterAdresse({ rue, ville, lienMaps: lienMaps || null, user: { iduser: p.iduser } }),
      );
      this.adresseForm.reset();
      this.notification.succes('Adresse ajoutée');
      this.chargerAdresses(p.iduser);
    } catch {
      // message affiché par l'intercepteur
    } finally {
      this.envoi.set(false);
    }
  }

  protected supprimerAdresse(a: Adresse): void {
    if (!a.idadr) return;
    this.userService.supprimerAdresse(a.idadr).subscribe(() => {
      this.notification.succes('Adresse supprimée');
      this.adresses.update((liste) => liste.filter((x) => x.idadr !== a.idadr));
    });
  }

  private async charger(): Promise<void> {
    const p = await this.auth.chargerProfil(true);
    this.profil.set(p);
    this.chargement.set(false);
    if (p) {
      this.form.reset({ prenom: p.prenom ?? '', nom: p.nom ?? '', telephone: p.telephone ?? '' });
      this.chargerAdresses(p.iduser);
    }
  }

  /** Pas d'endpoint « mes adresses » : filtre côté front sur user.iduser */
  private chargerAdresses(iduser: number): void {
    this.userService.listerAdresses().subscribe({
      next: (liste) => {
        this.adressesIndisponibles.set(false);
        this.adresses.set(liste.filter((a) => a.user?.iduser === iduser));
      },
      error: () => this.adressesIndisponibles.set(true),
    });
  }
}
