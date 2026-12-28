import { HttpClient } from '@angular/common/http';
import { ImageFx } from '../../shared/image';
import { Component, computed, inject, input, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatSelectModule } from '@angular/material/select';
import { MatTableModule } from '@angular/material/table';
import { AuthService } from '../../core/auth/auth.service';
import { NotificationService } from '../../core/notification.service';
import { ProduitRequest, ProduitResponse, RestaurantResponse, statutProduit } from '../../models';
import { RestaurantService } from '../../services/restaurant.service';
import { ConfirmDialog } from '../../shared/components/confirm-dialog';
import { EmptyState } from '../../shared/components/empty-state';
import { Loading } from '../../shared/components/loading';
import { StatusBadge } from '../../shared/components/status-badge';
import { PrixPipe } from '../../shared/pipes/prix.pipe';
import { ProductFormDialog } from './product-form-dialog';

@Component({
  selector: 'fx-my-products',
  imports: [ImageFx, MatButtonModule, MatIconModule, MatFormFieldModule, MatSelectModule, MatTableModule, Loading, EmptyState, StatusBadge, PrixPipe],
  template: `
    <div class="page">
      <div class="page-titre">
        <div>
          <h1><mat-icon>lunch_dining</mat-icon>{{ auth.estAdmin() ? 'Produits' : 'Mes produits' }}</h1>
          <p>{{ auth.estAdmin() ? 'Le menu de n’importe quel restaurant' : 'Le menu de vos restaurants' }}</p>
        </div>
        @if (restaurantChoisi()) {
          <button mat-flat-button (click)="ouvrir()"><mat-icon>add</mat-icon>Nouveau produit</button>
        }
      </div>

      @if (chargement()) {
        <fx-chargement />
      } @else if (restaurants().length === 0) {
        <fx-vide icone="add_business" message="Créez d'abord un restaurant pour ajouter des produits" />
      } @else {
        <mat-form-field appearance="outline" class="choix">
          <mat-label>Restaurant</mat-label>
          <mat-select [value]="restaurantId()" (selectionChange)="choisir($event.value)">
            @for (r of restaurants(); track r.id) {
              <mat-option [value]="r.id">{{ r.nom }}</mat-option>
            }
          </mat-select>
        </mat-form-field>

        @if (chargementProduits()) {
          <fx-chargement />
        } @else if (produits().length === 0) {
          <fx-vide icone="no_meals" message="Aucun produit dans ce restaurant">
            <button mat-flat-button (click)="ouvrir()">Ajouter un produit</button>
          </fx-vide>
        } @else {
          <div class="carte table-conteneur">
            <table mat-table [dataSource]="produits()">
              <ng-container matColumnDef="nom">
                <th mat-header-cell *matHeaderCellDef>Produit</th>
                <td mat-cell *matCellDef="let p">
                  <fx-image [url]="'/produits/' + p.id + '/image'" [modifiable]="true" [taille]="56" />
                  <strong>{{ p.nom }}</strong><br /><small class="texte-gris">{{ p.description || '—' }}</small>
                </td>
              </ng-container>
              <ng-container matColumnDef="prix">
                <th mat-header-cell *matHeaderCellDef>Prix</th>
                <td mat-cell *matCellDef="let p" class="prix">{{ p.prix | prix }}</td>
              </ng-container>
              <ng-container matColumnDef="quantite">
                <th mat-header-cell *matHeaderCellDef>Stock</th>
                <td mat-cell *matCellDef="let p">
                  <button mat-icon-button (click)="ajuster(p, p.quantite - 1, p.disponibilite)" [disabled]="p.quantite <= 0" aria-label="Diminuer"><mat-icon>remove</mat-icon></button>
                  {{ p.quantite }}
                  <button mat-icon-button (click)="ajuster(p, p.quantite + 1, p.quantite <= 0 || p.disponibilite)" aria-label="Augmenter"><mat-icon>add</mat-icon></button>
                </td>
              </ng-container>
              <ng-container matColumnDef="ventes">
                <th mat-header-cell *matHeaderCellDef>Ventes</th>
                <td mat-cell *matCellDef="let p">{{ p.nombreVentes ?? 0 }}</td>
              </ng-container>
              <ng-container matColumnDef="statut">
                <th mat-header-cell *matHeaderCellDef>Statut</th>
                <td mat-cell *matCellDef="let p"><fx-statut [statut]="statutProduit(p)" /></td>
              </ng-container>
              <ng-container matColumnDef="actions">
                <th mat-header-cell *matHeaderCellDef></th>
                <td mat-cell *matCellDef="let p" class="actions">
                  <button mat-button (click)="ajuster(p, p.quantite, !p.disponibilite)" [disabled]="p.quantite <= 0">
                    {{ p.disponibilite ? 'Rendre indisponible' : 'Rendre disponible' }}
                  </button>
                  <button mat-icon-button (click)="ouvrir(p)" aria-label="Modifier"><mat-icon>edit</mat-icon></button>
                  <button mat-icon-button (click)="supprimer(p)" aria-label="Supprimer"><mat-icon>delete</mat-icon></button>
                </td>
              </ng-container>
              <tr mat-header-row *matHeaderRowDef="colonnes"></tr>
              <tr mat-row *matRowDef="let p; columns: colonnes"></tr>
            </table>
          </div>
        }
      }
    </div>
  `,
  styles: `
    .choix { width: min(360px, 100%); }
    .table-conteneur { overflow-x: auto; padding: 0.5rem; }
    table { width: 100%; }
    .actions { text-align: right; white-space: nowrap; }
  `,
})
export class MyProductsPage {
  protected readonly statutProduit = statutProduit;
  /** ?restaurant=ID (lien depuis « Mes restaurants ») */
  readonly restaurant = input<string>();

  protected readonly auth = inject(AuthService);
  private readonly restaurantService = inject(RestaurantService);
  private readonly http = inject(HttpClient);
  private readonly notification = inject(NotificationService);
  private readonly dialog = inject(MatDialog);

  protected readonly colonnes = ['nom', 'prix', 'quantite', 'ventes', 'statut', 'actions'];
  protected readonly chargement = signal(true);
  protected readonly chargementProduits = signal(false);
  protected readonly restaurants = signal<RestaurantResponse[]>([]);
  protected readonly restaurantId = signal<number | null>(null);
  protected readonly produits = signal<ProduitResponse[]>([]);
  protected readonly restaurantChoisi = computed(() => this.restaurants().find((r) => r.id === this.restaurantId()) ?? null);

  constructor() {
    const appel = this.auth.estAdmin() ? this.restaurantService.lister() : this.restaurantService.mesRestaurants();
    appel.subscribe({
      next: (liste) => {
        this.restaurants.set(liste);
        this.chargement.set(false);
        const demande = Number(this.restaurant());
        const initial = liste.find((r) => r.id === demande) ?? liste[0];
        if (initial) this.choisir(initial.id);
      },
      error: () => this.chargement.set(false),
    });
  }

  protected choisir(id: number): void {
    this.restaurantId.set(id);
    this.chargerProduits();
  }

  protected ouvrir(produit?: ProduitResponse): void {
    const restaurantId = this.restaurantId();
    if (restaurantId == null) return;
    this.dialog
      .open(ProductFormDialog, { data: { restaurantId, produit: produit ?? null } })
      .afterClosed()
      .subscribe((req?: ProduitRequest & { image?: string }) => {
        if (!req) return;
        const { image, ...donnees } = req;
        const appel = produit ? this.restaurantService.modifierProduit(produit.id, donnees) : this.restaurantService.creerProduit(donnees);
        appel.subscribe((enregistre) => {
          if (!produit && image) {
            this.http.put(`/produits/${enregistre.id}/image`, { image }).subscribe(() => this.chargerProduits());
          }
          this.notification.succes(produit ? 'Produit modifié' : 'Produit ajouté');
          this.chargerProduits();
        });
      });
  }

  protected ajuster(p: ProduitResponse, quantite: number, disponibilite: boolean): void {
    this.restaurantService
      .modifierProduit(p.id, {
        nom: p.nom,
        description: p.description,
        prix: p.prix,
        quantite,
        disponibilite,
        restaurantId: this.restaurantId()!,
      })
      .subscribe(() => this.chargerProduits());
  }

  protected supprimer(produit: ProduitResponse): void {
    this.dialog
      .open(ConfirmDialog, {
        data: { titre: 'Supprimer le produit', message: `Supprimer « ${produit.nom} » du menu ?`, confirmer: 'Supprimer', danger: true },
      })
      .afterClosed()
      .subscribe((ok) => {
        if (!ok) return;
        this.restaurantService.supprimerProduit(produit.id).subscribe(() => {
          this.notification.succes('Produit supprimé');
          this.chargerProduits();
        });
      });
  }

  private chargerProduits(): void {
    const id = this.restaurantId();
    if (id == null) return;
    this.chargementProduits.set(true);
    this.restaurantService.produits(id).subscribe({
      next: (liste) => {
        this.produits.set(liste);
        this.chargementProduits.set(false);
      },
      error: () => this.chargementProduits.set(false),
    });
  }
}
