import { Component, computed, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { catchError, map, of } from 'rxjs';
import { NotificationService } from '../../core/notification.service';
import { MODES_PAIEMENT, ModePaiement, ProduitResponse, RestaurantResponse, UserResponse } from '../../models';
import { CommandeService } from '../../services/commande.service';
import { RestaurantService } from '../../services/restaurant.service';
import { UserService } from '../../services/user.service';
import { PrixPipe } from '../../shared/pipes/prix.pipe';

/** ADMIN : créer une commande pour un client (le clientId du body est pris en compte pour un ADMIN) */
import { LocationPicker, locationControl } from '../../shared/components/location-picker';

@Component({
  selector: 'fx-admin-new-order',
  imports: [LocationPicker, ReactiveFormsModule, RouterLink, MatButtonModule, MatFormFieldModule, MatIconModule, MatInputModule, MatSelectModule, PrixPipe],
  template: `
    <div class="page">
      <div class="page-titre">
        <div>
          <h1><mat-icon>add_shopping_cart</mat-icon>Nouvelle commande</h1>
          <p>Passer une commande au nom d'un client</p>
        </div>
        <a mat-button routerLink="/admin/commandes"><mat-icon>arrow_back</mat-icon>Commandes</a>
      </div>

      <div class="disposition">
        <form class="carte" [formGroup]="form">
          <mat-form-field appearance="outline" class="pleine-largeur">
            <mat-label>Client</mat-label>
            <mat-select formControlName="clientId">
              @for (u of clients(); track u.iduser) {
                <mat-option [value]="u.iduser">n° {{ u.iduser }} — {{ u.prenom }} {{ u.nom }} ({{ u.email }})</mat-option>
              }
            </mat-select>
            <mat-error>Choisissez un client</mat-error>
          </mat-form-field>
          <mat-form-field appearance="outline" class="pleine-largeur">
            <mat-label>Restaurant (ouvert)</mat-label>
            <mat-select formControlName="restaurantId" (selectionChange)="choisirRestaurant($event.value)">
              @for (r of restaurants(); track r.id) {
                <mat-option [value]="r.id">{{ r.nom }}</mat-option>
              }
            </mat-select>
            <mat-error>Choisissez un restaurant</mat-error>
          </mat-form-field>
          <mat-form-field appearance="outline" class="pleine-largeur">
            <mat-label>Adresse de livraison</mat-label>
            <input matInput formControlName="adresseLivraison" />
            <mat-error>L'adresse est obligatoire</mat-error>
          </mat-form-field>
          <fx-location-picker [control]="form.controls.position" label="Point de livraison" />
          <mat-form-field appearance="outline" class="pleine-largeur">
            <mat-label>Mode de paiement</mat-label>
            <mat-select formControlName="modePaiement">
              @for (m of modes; track m.valeur) {
                <mat-option [value]="m.valeur">{{ m.libelle }}</mat-option>
              }
            </mat-select>
          </mat-form-field>
        </form>

        <section class="carte">
          <h2>Produits</h2>
          @if (!produits().length) {
            <p class="texte-gris">Choisissez un restaurant pour voir son menu.</p>
          }
          @for (p of produits(); track p.id) {
            <div class="produit">
              <div>
                <strong>{{ p.nom }}</strong>
                <span class="prix">{{ p.prix | prix }}</span>
              </div>
              <div class="qte">
                <button mat-icon-button (click)="changer(p, -1)" [disabled]="!quantites()[p.id]"><mat-icon>remove</mat-icon></button>
                <span>{{ quantites()[p.id] ?? 0 }}</span>
                <button mat-icon-button (click)="changer(p, 1)" [disabled]="!p.disponibilite"><mat-icon>add</mat-icon></button>
              </div>
            </div>
          }
          <div class="total">
            <span>Total</span><span class="prix">{{ total() | prix }}</span>
          </div>
          <button mat-flat-button class="pleine-largeur" (click)="creer()" [disabled]="envoi() || !lignes().length">
            <mat-icon>check</mat-icon>Créer la commande
          </button>
        </section>
      </div>
    </div>
  `,
  styles: `
    .disposition { display: grid; grid-template-columns: 1fr 1fr; gap: 1.25rem; align-items: start; }
    @media (max-width: 900px) { .disposition { grid-template-columns: 1fr; } }
    .produit { display: flex; justify-content: space-between; align-items: center; padding: 0.4rem 0; border-bottom: 1px solid var(--fx-bordure); }
    .produit div:first-child { display: flex; flex-direction: column; }
    .qte { display: flex; align-items: center; }
    .qte span { min-width: 1.5rem; text-align: center; font-weight: 600; }
    .total { display: flex; justify-content: space-between; font-size: 1.15rem; font-weight: 700; margin: 1rem 0; }
  `,
})
export class AdminNewOrderPage {
  private readonly restaurantService = inject(RestaurantService);
  private readonly commandeService = inject(CommandeService);
  private readonly notification = inject(NotificationService);
  private readonly router = inject(Router);

  protected readonly modes = MODES_PAIEMENT;
  /** Seulement les comptes CLIENT actifs (ni restaurateurs, livreurs, admins, ni comptes bloqués) */
  protected readonly clients = toSignal(
    inject(UserService)
      .lister()
      .pipe(
        map((us) => us.filter((u) => u.role === 'CLIENT' && u.statut === 'ACTIF')),
        catchError(() => of([] as UserResponse[])),
      ),
    { initialValue: [] },
  );
  private readonly tousRestaurants = toSignal(this.restaurantService.lister().pipe(catchError(() => of([] as RestaurantResponse[]))), {
    initialValue: [],
  });
  protected readonly restaurants = computed(() => this.tousRestaurants().filter((r) => r.statut === 'OUVERT'));
  protected readonly produits = signal<ProduitResponse[]>([]);
  protected readonly quantites = signal<Record<number, number>>({});
  protected readonly envoi = signal(false);

  protected readonly lignes = computed(() =>
    Object.entries(this.quantites())
      .filter(([, q]) => q > 0)
      .map(([id, q]) => ({ produitId: Number(id), quantite: q })),
  );
  protected readonly total = computed(() => {
    const prix = new Map(this.produits().map((p) => [p.id, p.prix]));
    return this.lignes().reduce((t, l) => t + (prix.get(l.produitId) ?? 0) * l.quantite, 0);
  });

  protected readonly form = inject(FormBuilder).group({
    clientId: [null as number | null, Validators.required],
    restaurantId: [null as number | null, Validators.required],
    position: locationControl(),
    adresseLivraison: ['', Validators.required],
    modePaiement: ['ESPECES' as ModePaiement, Validators.required],
  });

  protected choisirRestaurant(id: number): void {
    this.quantites.set({});
    this.restaurantService.produits(id).subscribe((liste) => this.produits.set(liste));
  }

  protected changer(p: ProduitResponse, delta: number): void {
    this.quantites.update((q) => ({ ...q, [p.id]: Math.max(0, (q[p.id] ?? 0) + delta) }));
  }

  protected creer(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const v = this.form.getRawValue();
    this.envoi.set(true);
    this.commandeService
      .creer({
        clientId: v.clientId!,
        restaurantId: v.restaurantId!,
        adresseLivraison: v.adresseLivraison!,
        latitudeLivraison: v.position!.lat,
        longitudeLivraison: v.position!.lng,
        modePaiement: v.modePaiement!,
        lignes: this.lignes(),
      })
      .subscribe({
        next: (c) => {
          this.notification.succes(`Commande n° ${c.id} créée`);
          void this.router.navigate(['/commandes', c.id]);
        },
        error: () => this.envoi.set(false),
      });
  }
}
