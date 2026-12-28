import { ActivatedRoute } from '@angular/router';
import { Component, inject, signal, computed } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatIconModule } from '@angular/material/icon';
import { MatTabsModule } from '@angular/material/tabs';
import { MatTooltipModule } from '@angular/material/tooltip';
import { DemandesCompteService } from '../../core/demandes-compte.service';
import { NotificationService } from '../../core/notification.service';
import { AdminUserRequest, StatutUtilisateur, UserResponse } from '../../models';
import { UserService } from '../../services/user.service';
import { ConfirmDialog } from '../../shared/components/confirm-dialog';
import { Colonne, DataTable } from '../../shared/components/data-table';
import { Loading } from '../../shared/components/loading';
import { LibellePipe } from '../../shared/pipes/libelle.pipe';
import { UserFormDialog } from './user-form-dialog';

/** ADMIN : voir, modifier, bloquer/activer, supprimer les utilisateurs */
@Component({
  selector: 'fx-users',
  imports: [MatButtonModule, MatIconModule, MatTabsModule, MatTooltipModule, DataTable, Loading],
  template: `
    <div class="page">
      <div class="page-titre">
        <div>
          <h1><mat-icon>group</mat-icon>Utilisateurs</h1>
          <p>Modifier, bloquer, réactiver ou supprimer un compte ; valider les inscriptions</p>
        </div>
      </div>
      <mat-tab-group class="onglets" animationDuration="0ms" [selectedIndex]="onglet()" (selectedIndexChange)="onglet.set($event)">
        <mat-tab label="Utilisateurs">
          @if (chargement()) {
            <fx-chargement />
          } @else {
            <div class="carte">
              <label>Rôle :
                <select style="margin: 0 0 0.75rem 0.5rem; padding: 0.4rem" (change)="filtreRole.set($any($event.target).value)">
                  <option value="">Tous</option>
                  <option value="CLIENT">Client</option>
                  <option value="RESTAURATEUR">Restaurateur</option>
                  <option value="LIVREUR">Livreur</option>
                  <option value="ADMIN">Administrateur</option>
                </select>
              </label>
              <fx-table [colonnes]="colonnes" [donnees]="utilisateursFiltres()" [statuts]="['ACTIF', 'BLOQUE']" [actions]="actions" messageVide="Aucun utilisateur" />
            </div>
          }
        </mat-tab>
        <mat-tab>
          <ng-template mat-tab-label>
            Demandes en attente
            @if (demandes.nombre()) {
              <span class="pastille" aria-label="demandes en attente">{{ demandes.nombre() }}</span>
            }
          </ng-template>
          <div class="carte">
            <fx-table
              [colonnes]="colonnesDemandes"
              [donnees]="demandes.demandes()"
              [actions]="actionsDemande"
              messageVide="Aucune demande en attente"
            />
          </div>
        </mat-tab>
      </mat-tab-group>
      <ng-template #actionsDemande let-u>
        <button mat-button class="valider" (click)="valider(u)"><mat-icon>check_circle</mat-icon>Valider</button>
        <button mat-button class="refuser" (click)="refuser(u)"><mat-icon>cancel</mat-icon>Refuser</button>
      </ng-template>
      <ng-template #actions let-u>
        <button mat-icon-button (click)="modifier(u)" matTooltip="Modifier"><mat-icon>edit</mat-icon></button>
        @if (u.statut === 'BLOQUE') {
          <button mat-icon-button (click)="changerStatut(u, 'ACTIF')" matTooltip="Activer"><mat-icon>lock_open</mat-icon></button>
        } @else {
          <button mat-icon-button (click)="changerStatut(u, 'BLOQUE')" matTooltip="Bloquer"><mat-icon>block</mat-icon></button>
        }
        <button mat-icon-button (click)="supprimer(u)" matTooltip="Supprimer"><mat-icon>delete</mat-icon></button>
      </ng-template>
    </div>
  `,
  styles: `
    .onglets { margin-top: 0.5rem; }
    .onglets .carte { margin-top: 1rem; }
    .pastille {
      margin-left: 0.5rem;
      padding: 0 0.45rem;
      min-width: 1.3rem;
      border-radius: 999px;
      background: var(--fx-rouge);
      color: #fff;
      font-size: 0.75rem;
      font-weight: 600;
    }
    .valider { color: #86efac; }
    .refuser { color: #ffb3ba; }
  `,
})
export class UsersPage {
  private readonly userService = inject(UserService);
  private readonly notification = inject(NotificationService);
  private readonly dialog = inject(MatDialog);
  private readonly libelle = new LibellePipe();

  protected readonly colonnes: Colonne[] = [
    { cle: 'prenom', libelle: 'Prénom' },
    { cle: 'nom', libelle: 'Nom' },
    { cle: 'email', libelle: 'Email' },
    { cle: 'telephone', libelle: 'Téléphone' },
    { cle: 'role', libelle: 'Rôle', type: 'enum' },
    { cle: 'statut', libelle: 'Statut', type: 'statut' },
  ];
  protected readonly colonnesDemandes: Colonne[] = [
    { cle: 'prenom', libelle: 'Prénom' },
    { cle: 'nom', libelle: 'Nom' },
    { cle: 'email', libelle: 'Email' },
    { cle: 'roleDemande', libelle: 'Type demandé', type: 'enum' },
    { cle: 'dateDemande', libelle: 'Date', type: 'date' },
  ];
  protected readonly demandes = inject(DemandesCompteService);
  protected readonly onglet = signal(inject(ActivatedRoute).snapshot.queryParamMap.get('onglet') === 'demandes' ? 1 : 0);
  protected readonly filtreRole = signal('');
  protected readonly utilisateursFiltres = computed(() =>
    this.utilisateurs().filter((u) => !this.filtreRole() || u.role === this.filtreRole()),
  );
  protected readonly chargement = signal(true);
  protected readonly utilisateurs = signal<UserResponse[]>([]);

  constructor() {
    this.charger();
    void this.demandes.rafraichir();
  }

  protected valider(u: UserResponse): void {
    const type = this.libelle.transform(u.roleDemande ?? 'CLIENT');
    this.confirmer(
      'Valider la demande',
      `Valider le compte ${type} de ${u.prenom ?? ''} ${u.nom ?? ''} (${u.email ?? 'sans email'}) ? Le rôle ${type} lui sera attribué dans Keycloak.`,
      'Valider',
      () =>
        this.userService.validerDemande(u.iduser).subscribe((res) => {
          this.notification.succes(
            res.avertissement
              ? `Compte validé. ${res.avertissement}`
              : `Compte ${type} validé${res.livreurId ? ` (fiche livreur n° ${res.livreurId} créée)` : ''}`,
          );
          this.apresDemande(res.utilisateur);
        }),
    );
  }

  protected refuser(u: UserResponse): void {
    this.confirmer(
      'Refuser la demande',
      `Refuser la demande de ${u.prenom ?? ''} ${u.nom ?? ''} (${u.email ?? 'sans email'}) ? Son compte sera bloqué.`,
      'Refuser',
      () =>
        this.userService.refuserDemande(u.iduser).subscribe((maj) => {
          this.notification.succes('Demande refusée : compte bloqué');
          this.apresDemande(maj);
        }),
      true,
    );
  }

  /** Liste des utilisateurs mise à jour et demandes rechargées (badge du menu compris) */
  private apresDemande(maj: UserResponse): void {
    this.utilisateurs.update((liste) => liste.map((x) => (x.iduser === maj.iduser ? maj : x)));
    void this.demandes.rafraichir();
  }

  protected modifier(u: UserResponse): void {
    this.dialog
      .open(UserFormDialog, { data: u })
      .afterClosed()
      .subscribe((req?: AdminUserRequest) => req && this.enregistrer(u, req, 'Utilisateur modifié'));
  }

  protected changerStatut(u: UserResponse, statut: StatutUtilisateur): void {
    const bloquer = statut === 'BLOQUE';
    this.confirmer(
      bloquer ? 'Bloquer le compte' : 'Réactiver le compte',
      `${bloquer ? 'Bloquer' : 'Réactiver'} ${u.prenom ?? ''} ${u.nom ?? ''} (${u.email ?? 'sans email'}) ?`,
      bloquer ? 'Bloquer' : 'Activer',
      () =>
        // PUT /api/User/admin/modifier/{id} attend l'objet complet
        this.enregistrer(
          u,
          { nom: u.nom, prenom: u.prenom, email: u.email, telephone: u.telephone, role: u.role ?? 'CLIENT', statut },
          bloquer ? 'Compte bloqué' : 'Compte réactivé',
        ),
      bloquer,
    );
  }

  protected supprimer(u: UserResponse): void {
    this.confirmer(
      "Supprimer l'utilisateur",
      `Supprimer définitivement ${u.prenom ?? ''} ${u.nom ?? ''} et ses adresses ?`,
      'Supprimer',
      () =>
        this.userService.supprimer(u.iduser).subscribe(() => {
          this.utilisateurs.update((liste) => liste.filter((x) => x.iduser !== u.iduser));
          this.notification.succes('Utilisateur supprimé');
        }),
      true,
    );
  }

  private enregistrer(u: UserResponse, req: AdminUserRequest, succes: string): void {
    this.userService.modifierAdmin(u.iduser, req).subscribe((maj) => {
      this.utilisateurs.update((liste) => liste.map((x) => (x.iduser === maj.iduser ? maj : x)));
      this.notification.succes(succes);
    });
  }

  private confirmer(titre: string, message: string, confirmer: string, action: () => unknown, danger = false): void {
    this.dialog
      .open(ConfirmDialog, { data: { titre, message, confirmer, danger } })
      .afterClosed()
      .subscribe((ok) => ok && action());
  }

  private charger(): void {
    this.userService.lister().subscribe({
      next: (liste) => {
        this.utilisateurs.set(liste);
        this.chargement.set(false);
      },
      error: () => this.chargement.set(false),
    });
  }
}
