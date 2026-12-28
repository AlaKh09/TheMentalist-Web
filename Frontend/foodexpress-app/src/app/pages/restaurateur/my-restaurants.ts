import { DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatIconModule } from '@angular/material/icon';
import { MatTooltipModule } from '@angular/material/tooltip';
import { firstValueFrom } from 'rxjs';
import { AuthService } from '../../core/auth/auth.service';
import { NotificationService } from '../../core/notification.service';
import { UserService } from '../../services/user.service';
import { RestaurantRequest, RestaurantResponse } from '../../models';
import { RestaurantService } from '../../services/restaurant.service';
import { EmptyState } from '../../shared/components/empty-state';
import { Loading } from '../../shared/components/loading';
import { StatusBadge } from '../../shared/components/status-badge';
import { RestaurantFormDialog } from './restaurant-form-dialog';

@Component({
  selector: 'fx-my-restaurants',
  imports: [RouterLink, DatePipe, MatButtonModule, MatIconModule, MatTooltipModule, Loading, EmptyState, StatusBadge],
  template: `
    <div class="page">
      <div class="page-titre">
        <div>
          <h1><mat-icon>storefront</mat-icon>{{ auth.estAdmin() ? 'Tous les restaurants' : 'Mes restaurants' }}</h1>
          <p>Gérez vos établissements</p>
        </div>
        <button mat-flat-button (click)="ouvrir()"><mat-icon>add</mat-icon>Nouveau restaurant</button>
      </div>

      @if (chargement()) {
        <fx-chargement />
      } @else if (restaurants().length === 0) {
        <fx-vide icone="add_business" message="Vous n'avez pas encore de restaurant">
          <button mat-flat-button (click)="ouvrir()">Créer mon restaurant</button>
        </fx-vide>
      } @else {
        <div class="grille">
          @for (r of restaurants(); track r.id) {
            <article class="carte resto">
              <div class="entete">
                <h3>{{ r.nom }}</h3>
                <fx-statut [statut]="r.statut" />
              </div>
              @if (r.statut === 'EN_ATTENTE_VALIDATION') {
                <p class="attente"><mat-icon>hourglass_top</mat-icon>En attente de validation par un administrateur</p>
              }
              <p class="texte-gris">{{ r.description || 'Pas de description' }}</p>
              <p class="info"><mat-icon>place</mat-icon>{{ r.adresse }}</p>
              <p class="info"><mat-icon>call</mat-icon>{{ r.telephone }}</p>
              <p class="info"><mat-icon>mail</mat-icon>{{ r.email }}</p>
              @if (r.dateCreation) {
                <p class="texte-gris petit">Créé le {{ r.dateCreation | date: 'dd/MM/yyyy' }} · {{ r.produits?.length ?? 0 }} produit(s)</p>
              }
              <div class="ligne-actions">
                @if (refuses().includes(r.id)) {
                  <strong style="color: var(--fx-rouge)">Refusé : bloqué jusqu’à l’accord de l’admin</strong>
                } @else if (r.statut !== 'EN_ATTENTE_VALIDATION') {
                  <button mat-flat-button (click)="basculer(r)">
                    <mat-icon>{{ r.statut === 'OUVERT' ? 'lock' : 'storefront' }}</mat-icon>{{ r.statut === 'OUVERT' ? 'Fermer' : 'Ouvrir' }}
                  </button>
                }
                <button mat-stroked-button (click)="ouvrir(r)"><mat-icon>edit</mat-icon>Modifier</button>
                <a mat-button [routerLink]="['/restaurateur/produits']" [queryParams]="{ restaurant: r.id }">
                  <mat-icon>lunch_dining</mat-icon>Produits
                </a>
                <a mat-icon-button [routerLink]="['/restos', r.id]" matTooltip="Voir la page publique">
                  <mat-icon>visibility</mat-icon>
                </a>
              </div>
            </article>
          }
        </div>
      }
    </div>
  `,
  styles: `
    .resto { display: flex; flex-direction: column; gap: 0.3rem; }
    .entete { display: flex; justify-content: space-between; align-items: center; gap: 0.5rem; }
    .entete h3 { margin: 0; }
    .resto p { margin: 0.1rem 0; }
    .info { display: flex; align-items: center; gap: 0.3rem; font-size: 0.9rem; }
    .info mat-icon { font-size: 18px; width: 18px; height: 18px; color: var(--fx-rouge); }
    .attente {
      display: flex;
      align-items: center;
      gap: 0.3rem;
      background: rgba(249, 115, 22, 0.14);
      color: #fdba74;
      padding: 0.4rem 0.6rem;
      border-radius: 8px;
      font-size: 0.85rem;
    }
    .petit { font-size: 0.8rem; }
    .ligne-actions { margin-top: auto; padding-top: 0.8rem; }
  `,
})
export class MyRestaurantsPage {
  protected readonly auth = inject(AuthService);
  private readonly userService = inject(UserService);
  private readonly restaurantService = inject(RestaurantService);
  private readonly notification = inject(NotificationService);
  private readonly dialog = inject(MatDialog);

  protected readonly chargement = signal(true);
  protected readonly restaurants = signal<RestaurantResponse[]>([]);

  constructor() {
    this.charger();
  }

  protected async ouvrir(restaurant?: RestaurantResponse): Promise<void> {
    const admin = this.auth.estAdmin();
    const utilisateurs = admin ? await firstValueFrom(this.userService.lister()).catch(() => []) : [];
    this.dialog
      .open(RestaurantFormDialog, { data: { restaurant: restaurant ?? null, admin, utilisateurs } })
      .afterClosed()
      .subscribe((req?: RestaurantRequest) => {
        if (!req) return;
        const appel = restaurant ? this.restaurantService.modifier(restaurant.id, req) : this.restaurantService.creer(req);
        appel.subscribe((r) => {
          this.notification.succes(
            restaurant ? 'Restaurant modifié' : `Restaurant créé (statut : ${r.statut === 'EN_ATTENTE_VALIDATION' ? 'en attente de validation' : r.statut})`,
          );
          this.charger();
        });
      });
  }

  protected basculer(r: RestaurantResponse): void {
    const ouvert = r.statut !== 'OUVERT';
    this.restaurantService.changerOuverture(r.id, ouvert).subscribe(() => {
      this.notification.succes(ouvert ? 'Restaurant ouvert' : 'Restaurant fermé');
      this.charger();
    });
  }

  protected readonly refuses = signal<number[]>([]);

  private charger(): void {
    this.restaurantService.refuses().subscribe((ids) => this.refuses.set(ids));
    // /restaurants/mes-restaurants est réservé au RESTAURATEUR : l'admin voit tout
    const appel = this.auth.estAdmin() ? this.restaurantService.lister() : this.restaurantService.mesRestaurants();
    appel.subscribe({
      next: (liste) => {
        this.restaurants.set(liste);
        this.chargement.set(false);
      },
      error: () => this.chargement.set(false),
    });
  }
}
