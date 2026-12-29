import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatIconModule } from '@angular/material/icon';
import { MatMenuModule } from '@angular/material/menu';
import { MatTooltipModule } from '@angular/material/tooltip';
import { catchError, firstValueFrom, of } from 'rxjs';
import { NotificationService } from '../../core/notification.service';
import { RestaurantRequest, RestaurantResponse, StatutRestaurant, UserResponse } from '../../models';
import { RestaurantService } from '../../services/restaurant.service';
import { UserService } from '../../services/user.service';
import { ConfirmDialog } from '../../shared/components/confirm-dialog';
import { Colonne, DataTable } from '../../shared/components/data-table';
import { Loading } from '../../shared/components/loading';
import { StatusBadge } from '../../shared/components/status-badge';
import { RestaurantFormDialog } from '../restaurateur/restaurant-form-dialog';

const LIBELLES: Record<StatutRestaurant, string> = {
  OUVERT: 'Ouvert',
  FERME: 'Fermé',
  EN_ATTENTE_VALIDATION: 'En attente de validation',
};

/** ADMIN : créer, modifier, valider / ouvrir / fermer, supprimer les restaurants */
@Component({
  selector: 'fx-admin-restaurants',
  imports: [RouterLink, MatButtonModule, MatIconModule, MatMenuModule, MatTooltipModule, DataTable, Loading, StatusBadge],
  template: `
    <div class="page">
      <div class="page-titre">
        <div>
          <h1><mat-icon>storefront</mat-icon>Restaurants</h1>
          <p>Valider (Ouvert) ou refuser (Fermé), modifier, supprimer</p>
        </div>
        <button mat-flat-button (click)="ouvrir()"><mat-icon>add</mat-icon>Nouveau restaurant</button>
      </div>
      @if (chargement()) {
        <fx-chargement />
      } @else {
        <div class="carte">
          <fx-table
            [colonnes]="colonnes"
            [donnees]="restaurants()"
            [statuts]="['EN_ATTENTE_VALIDATION', 'OUVERT', 'FERME']"
            [actions]="actions"
            messageVide="Aucun restaurant"
          />
        </div>
      }
      <ng-template #actions let-r>
        @if (r.statut === 'EN_ATTENTE_VALIDATION') {
          <button mat-stroked-button class="contour-succes" (click)="changerStatut(r, 'OUVERT')"><mat-icon>check</mat-icon>Valider</button>
          <button mat-stroked-button class="contour-danger" (click)="changerStatut(r, 'FERME')"><mat-icon>close</mat-icon>Refuser</button>
        } @else {
          <button mat-icon-button [matMenuTriggerFor]="menuStatut" matTooltip="Changer le statut"><mat-icon>sync_alt</mat-icon></button>
          <mat-menu #menuStatut="matMenu">
            @for (s of statutsPossibles(r.statut); track s) {
              <button mat-menu-item (click)="changerStatut(r, s)"><fx-statut [statut]="s" /></button>
            }
          </mat-menu>
        }
        <a mat-icon-button routerLink="/admin/produits" [queryParams]="{ restaurant: r.id }" matTooltip="Produits">
          <mat-icon>lunch_dining</mat-icon>
        </a>
        <a mat-icon-button [routerLink]="['/restos', r.id]" matTooltip="Voir la page publique"><mat-icon>visibility</mat-icon></a>
        <button mat-icon-button (click)="ouvrir(r)" matTooltip="Modifier"><mat-icon>edit</mat-icon></button>
        <button mat-icon-button (click)="supprimer(r)" matTooltip="Supprimer"><mat-icon>delete</mat-icon></button>
      </ng-template>
    </div>
  `,
  styles: `.contour-succes, .contour-danger { margin-right: 0.3rem; }`,
})
export class AdminRestaurantsPage {
  private readonly restaurantService = inject(RestaurantService);
  private readonly userService = inject(UserService);
  private readonly notification = inject(NotificationService);
  private readonly dialog = inject(MatDialog);

  protected readonly colonnes: Colonne[] = [
    { cle: 'id', libelle: 'N°' },
    { cle: 'nom', libelle: 'Nom' },
    { cle: 'email', libelle: 'Email' },
    { cle: 'adresse', libelle: 'Adresse' },
    { cle: 'partenaireId', libelle: 'Partenaire' },
    { cle: 'dateCreation', libelle: 'Créé le', type: 'date' },
    { cle: 'statut', libelle: 'Statut', type: 'statut' },
  ];
  protected readonly chargement = signal(true);
  protected readonly restaurants = signal<RestaurantResponse[]>([]);

  constructor() {
    this.charger();
  }

  protected statutsPossibles(actuel: StatutRestaurant): StatutRestaurant[] {
    return (['OUVERT', 'FERME', 'EN_ATTENTE_VALIDATION'] as StatutRestaurant[]).filter((s) => s !== actuel);
  }

  protected async ouvrir(restaurant?: RestaurantResponse): Promise<void> {
    const utilisateurs = await firstValueFrom(this.userService.lister().pipe(catchError(() => of([] as UserResponse[]))));
    this.dialog
      .open(RestaurantFormDialog, { data: { restaurant: restaurant ?? null, admin: true, utilisateurs } })
      .afterClosed()
      .subscribe((req?: RestaurantRequest) => {
        if (!req) return;
        const appel = restaurant ? this.restaurantService.modifier(restaurant.id, req) : this.restaurantService.creer(req);
        appel.subscribe(() => {
          this.notification.succes(restaurant ? 'Restaurant modifié' : 'Restaurant créé');
          this.charger();
        });
      });
  }

  protected changerStatut(r: RestaurantResponse, statut: StatutRestaurant): void {
    this.confirmer(
      'Changer le statut',
      `Passer « ${r.nom} » au statut ${LIBELLES[statut]} ?`,
      'Confirmer',
      () =>
        // PUT /restaurants/{id} : RestaurantRequest complet, statut pris en compte pour un ADMIN
        this.restaurantService
          .modifier(r.id, {
            nom: r.nom,
            email: r.email,
            adresse: r.adresse,
            latitude: r.latitude,
            longitude: r.longitude,
            telephone: r.telephone,
            description: r.description,
            partenaireId: r.partenaireId,
            statut,
          })
          .subscribe((maj) => {
            this.restaurants.update((liste) => liste.map((x) => (x.id === maj.id ? maj : x)));
            this.notification.succes(`« ${maj.nom} » : ${LIBELLES[statut]}`);
          }),
      statut === 'FERME',
    );
  }

  protected supprimer(r: RestaurantResponse): void {
    this.confirmer(
      'Supprimer le restaurant',
      `Supprimer définitivement « ${r.nom} » et ses produits ?`,
      'Supprimer',
      () =>
        this.restaurantService.supprimer(r.id).subscribe(() => {
          this.restaurants.update((liste) => liste.filter((x) => x.id !== r.id));
          this.notification.succes('Restaurant supprimé');
        }),
      true,
    );
  }

  private confirmer(titre: string, message: string, confirmer: string, action: () => unknown, danger = false): void {
    this.dialog
      .open(ConfirmDialog, { data: { titre, message, confirmer, danger } })
      .afterClosed()
      .subscribe((ok) => ok && action());
  }

  private charger(): void {
    this.restaurantService.lister().subscribe({
      next: (liste) => {
        this.restaurants.set(liste);
        this.chargement.set(false);
      },
      error: () => this.chargement.set(false),
    });
  }
}
