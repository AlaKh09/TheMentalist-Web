import { Component, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatIconModule } from '@angular/material/icon';
import { MatTooltipModule } from '@angular/material/tooltip';
import { NotificationService } from '../../core/notification.service';
import { AdminUserRequest, StatutUtilisateur, UserResponse } from '../../models';
import { UserService } from '../../services/user.service';
import { ConfirmDialog } from '../../shared/components/confirm-dialog';
import { Colonne, DataTable } from '../../shared/components/data-table';
import { Loading } from '../../shared/components/loading';
import { UserFormDialog } from './user-form-dialog';

/** ADMIN : voir, modifier, bloquer/activer, supprimer les utilisateurs */
@Component({
  selector: 'fx-users',
  imports: [MatButtonModule, MatIconModule, MatTooltipModule, DataTable, Loading],
  template: `
    <div class="page">
      <div class="page-titre">
        <div>
          <h1><mat-icon>group</mat-icon>Utilisateurs</h1>
          <p>Modifier, bloquer, réactiver ou supprimer un compte</p>
        </div>
      </div>
      @if (chargement()) {
        <fx-chargement />
      } @else {
        <div class="carte">
          <fx-table [colonnes]="colonnes" [donnees]="utilisateurs()" [statuts]="['ACTIF', 'BLOQUE']" [actions]="actions" messageVide="Aucun utilisateur" />
        </div>
      }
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
})
export class UsersPage {
  private readonly userService = inject(UserService);
  private readonly notification = inject(NotificationService);
  private readonly dialog = inject(MatDialog);

  protected readonly colonnes: Colonne[] = [
    { cle: 'iduser', libelle: 'N°' },
    { cle: 'prenom', libelle: 'Prénom' },
    { cle: 'nom', libelle: 'Nom' },
    { cle: 'email', libelle: 'Email' },
    { cle: 'telephone', libelle: 'Téléphone' },
    { cle: 'role', libelle: 'Rôle', type: 'enum' },
    { cle: 'statut', libelle: 'Statut', type: 'statut' },
  ];
  protected readonly chargement = signal(true);
  protected readonly utilisateurs = signal<UserResponse[]>([]);

  constructor() {
    this.charger();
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
      `Supprimer définitivement ${u.prenom ?? ''} ${u.nom ?? ''} (n° ${u.iduser}) et ses adresses ?`,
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
