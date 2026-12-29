import { AideService } from '../../services/aide.service';
import { Component, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatRadioModule } from '@angular/material/radio';
import { MatSelectModule } from '@angular/material/select';
import { MatStepperModule } from '@angular/material/stepper';
import { firstValueFrom } from 'rxjs';
import { AuthService } from '../../core/auth/auth.service';
import { NotificationService } from '../../core/notification.service';
import { Adresse, CommandeResponse, MODES_PAIEMENT, ModePaiement, Paiement } from '../../models';
import { CommandeService } from '../../services/commande.service';
import { PaiementService } from '../../services/paiement.service';
import { PanierService } from '../../services/panier.service';
import { UserService } from '../../services/user.service';
import { EmptyState } from '../../shared/components/empty-state';
import { StatusBadge } from '../../shared/components/status-badge';
import { LibellePipe } from '../../shared/pipes/libelle.pipe';
import { PrixPipe } from '../../shared/pipes/prix.pipe';

import { LocationPicker, locationControl } from '../../shared/components/location-picker';

@Component({
  selector: 'fx-checkout',
  imports: [
    LocationPicker,
    ReactiveFormsModule,
    RouterLink,
    MatStepperModule,
    MatButtonModule,
    MatIconModule,
    MatFormFieldModule,
    MatInputModule,
    MatRadioModule,
    MatSelectModule,
    MatProgressSpinnerModule,
    EmptyState,
    StatusBadge,
    PrixPipe,
    LibellePipe,
  ],
  template: `
    <div class="page etroite">
      <div class="page-titre">
        <h1><mat-icon>receipt_long</mat-icon>Passer commande</h1>
      </div>

      @if (panier.estVide() && !commande()) {
        <fx-vide icone="remove_shopping_cart" message="Votre panier est vide">
          <a mat-flat-button routerLink="/restos">Choisir un restaurant</a>
        </fx-vide>
      } @else {
        <mat-stepper linear #stepper class="carte" [orientation]="'vertical'">
          <!-- 1. Récapitulatif -->
          <mat-step label="Récapitulatif" [completed]="true" [editable]="!commande()">
            <p>Restaurant : <strong>{{ panier.restaurantNom() }}</strong></p>
            <ul class="recap">
              @for (a of panier.articles(); track a.produit.id) {
                <li><span>{{ a.quantite }} × {{ a.produit.nom }}</span><span>{{ a.produit.prix * a.quantite | prix }}</span></li>
              }
            </ul>
            <p class="total">Total estimé : <span class="prix">{{ panier.total() | prix }}</span></p>
            <div class="ligne-actions">
              <a mat-button routerLink="/client/panier">Modifier le panier</a>
              <button mat-flat-button matStepperNext>Continuer</button>
            </div>
          </mat-step>

          <!-- 2. Livraison et paiement -->
          <mat-step label="Livraison et paiement" [stepControl]="form" [editable]="!commande()">
            <form [formGroup]="form" class="formulaire">
              @if (adresses().length) {
                <mat-form-field appearance="outline">
                  <mat-label>Mes adresses enregistrées</mat-label>
                  <mat-select (selectionChange)="choisirAdresse($event.value)">
                    @for (a of adresses(); track a.idadr) {
                      <mat-option [value]="a">{{ a.rue }}, {{ a.ville }}</mat-option>
                    }
                  </mat-select>
                </mat-form-field>
              }
              <mat-form-field appearance="outline">
                <mat-label>Adresse de livraison</mat-label>
                <mat-icon matPrefix>place</mat-icon>
                <textarea matInput formControlName="adresseLivraison" rows="2" placeholder="Rue, ville"></textarea>
                @if (form.controls.adresseLivraison.hasError('required')) {
                  <mat-error>L'adresse de livraison est obligatoire</mat-error>
                }
              </mat-form-field>

              <fx-location-picker [control]="form.controls.position" label="Point de livraison" />
              <label class="label">Mode de paiement</label>
              <mat-radio-group formControlName="modePaiement" class="modes">
                @for (m of modes; track m.valeur) {
                  <mat-radio-button [value]="m.valeur" class="mode">
                    <mat-icon>{{ m.icone }}</mat-icon> {{ m.libelle }}
                  </mat-radio-button>
                }
              </mat-radio-group>
            </form>
            <div class="ligne-actions">
              <button mat-button matStepperPrevious>Retour</button>
              <button mat-flat-button matStepperNext>Continuer</button>
            </div>
          </mat-step>

          <!-- 3. Confirmation (+ paiement en ligne) -->
          <mat-step label="Confirmation">
            @if (!commande()) {
              <p>Livraison à : <strong>{{ form.value.adresseLivraison }}</strong></p>
              <p>Paiement : <strong>{{ form.value.modePaiement | libelle }}</strong></p>
              @if (solde() > 0) {
                <p>Compensation appliquée automatiquement : -{{ (solde() < panier.total() ? solde() : panier.total()) | prix }}</p>
              }
              <p class="total">À payer : <span class="prix">{{ (solde() < panier.total() ? panier.total() - solde() : 0) | prix }}</span></p>
              <div class="ligne-actions">
                <button mat-button matStepperPrevious [disabled]="envoi()">Retour</button>
                <button mat-flat-button (click)="commander()" [disabled]="envoi()">
                  @if (envoi()) { <mat-spinner diameter="18" /> } @else { <mat-icon>check</mat-icon> }
                  Confirmer la commande
                </button>
              </div>
            } @else {
              @let c = commande()!;
              <div class="succes">
                <mat-icon>check_circle</mat-icon>
                <div>
                  <h3>Commande n° {{ c.id }} enregistrée</h3>
                  <p>Statut : <fx-statut [statut]="c.statut" /> · Montant : <span class="prix">{{ c.montantTotal | prix }}</span></p>
                </div>
              </div>

              @if (enLigne()) {
                <div class="paiement carte">
                  <h3><mat-icon>credit_card</mat-icon> Paiement en ligne (simulé)</h3>
                  @if (paiement(); as p) {
                    <p>Paiement : <fx-statut [statut]="p.statut" /></p>
                  }
                  @if (paiement()?.statut === 'ACCEPTE') {
                    <p class="texte-gris">Paiement accepté : votre commande va être confirmée.</p>
                  } @else {
                    <button mat-flat-button class="btn-vert" (click)="payer()" [disabled]="envoi()">
                      @if (envoi()) { <mat-spinner diameter="18" /> } @else { <mat-icon>lock</mat-icon> }
                      Payer {{ c.montantTotal | prix }}
                    </button>
                  }
                </div>
              }

              <div class="ligne-actions">
                <a mat-flat-button [routerLink]="['/commandes', c.id]"><mat-icon>local_shipping</mat-icon>Suivre ma commande</a>
                <a mat-button routerLink="/client/commandes">Mes commandes</a>
              </div>
            }
          </mat-step>
        </mat-stepper>
      }
    </div>
  `,
  styles: `
    .etroite { max-width: 820px; }
    .recap { list-style: none; padding: 0; margin: 0 0 1rem; }
    .recap li { display: flex; justify-content: space-between; padding: 0.4rem 0; border-bottom: 1px dashed var(--fx-bordure); }
    .total { font-size: 1.1rem; font-weight: 600; }
    .formulaire { display: flex; flex-direction: column; max-width: 560px; }
    .label { font-weight: 600; margin-bottom: 0.5rem; }
    .modes { display: flex; flex-direction: column; gap: 0.4rem; margin-bottom: 1rem; }
    .mode mat-icon { vertical-align: middle; color: var(--fx-rouge); margin: 0 0.3rem; }
    .succes { display: flex; gap: 1rem; align-items: center; background: rgba(34, 197, 94, 0.1); border: 1px solid rgba(134, 239, 172, 0.35); border-radius: 12px; padding: 1rem; margin-bottom: 1rem; }
    .succes > mat-icon { color: #86efac; font-size: 44px; width: 44px; height: 44px; }
    .succes h3 { margin: 0; }
    .succes p { margin: 0.3rem 0 0; display: flex; align-items: center; gap: 0.4rem; flex-wrap: wrap; }
    .paiement { margin-bottom: 1rem; border: 1px solid var(--fx-rouge); }
    .paiement h3 { display: flex; align-items: center; gap: 0.4rem; margin-top: 0; }
    button mat-spinner { display: inline-block; margin-right: 0.4rem; }
  `,
})
export class CheckoutPage {
  protected readonly solde = signal(0);
  private readonly chargementSolde = inject(AideService).solde().subscribe((s) => this.solde.set(s.solde));
  protected readonly panier = inject(PanierService);
  private readonly auth = inject(AuthService);
  private readonly commandeService = inject(CommandeService);
  private readonly paiementService = inject(PaiementService);
  private readonly userService = inject(UserService);
  private readonly notification = inject(NotificationService);
  private readonly router = inject(Router);

  protected readonly modes = MODES_PAIEMENT;
  protected readonly envoi = signal(false);
  protected readonly commande = signal<CommandeResponse | null>(null);
  protected readonly paiement = signal<Paiement | null>(null);
  protected readonly adresses = signal<Adresse[]>([]);
  protected readonly enLigne = computed(() => this.commande()?.modePaiement === 'EN_LIGNE_SIMULE');

  protected readonly form = inject(FormBuilder).nonNullable.group({
    position: locationControl(),
    adresseLivraison: ['', [Validators.required, Validators.pattern(/\S/)]],
    modePaiement: ['EN_LIGNE_SIMULE' as ModePaiement, Validators.required],
  });

  constructor() {
    void this.panier.verifier();
    void this.chargerAdresses();
  }

  protected choisirAdresse(a: Adresse): void {
    this.form.controls.position.reset();
    this.form.controls.adresseLivraison.setValue(`${a.rue}, ${a.ville}`);
  }

  protected async commander(): Promise<void> {
    if (this.form.invalid || this.panier.estVide()) return;
    this.envoi.set(true);
    try {
      const profil = await this.auth.chargerProfil();
      const { adresseLivraison, modePaiement, position } = this.form.getRawValue();
      const commande = await firstValueFrom(
        this.commandeService.creer({
          // remplacé côté backend par l'id du client connecté
          clientId: profil?.iduser ?? 0,
          restaurantId: this.panier.restaurantId()!,
          adresseLivraison: adresseLivraison.trim(),
          latitudeLivraison: position!.lat,
          longitudeLivraison: position!.lng,
          modePaiement,
          lignes: this.panier.lignes(),
        }),
      );
      this.commande.set(commande);
      this.panier.vider();
      this.notification.succes(`Commande n° ${commande.id} enregistrée`);
    } catch {
      // message affiché par l'intercepteur d'erreurs
    } finally {
      this.envoi.set(false);
    }
  }

  /** Paiement en ligne : création (EN_ATTENTE) puis confirmation (ACCEPTE) */
  protected async payer(): Promise<void> {
    const c = this.commande();
    if (!c) return;
    this.envoi.set(true);
    try {
      let p = this.paiement() ?? (await firstValueFrom(this.paiementService.creer({ commandeId: c.id, type: 'EN_LIGNE_SIMULE' })));
      this.paiement.set(p);
      if (p.statut === 'EN_ATTENTE') {
        p = await firstValueFrom(this.paiementService.confirmer(p.id));
        this.paiement.set(p);
      }
      this.notification.succes('Paiement accepté');
      // La commande passe à CONFIRMEE de façon asynchrone (RabbitMQ)
      setTimeout(() => void this.router.navigate(['/commandes', c.id]), 1500);
    } catch {
      // message affiché par l'intercepteur d'erreurs
    } finally {
      this.envoi.set(false);
    }
  }

  private async chargerAdresses(): Promise<void> {
    const profil = await this.auth.chargerProfil();
    if (!profil) return;
    this.userService.listerAdresses().subscribe({
      next: (liste) => this.adresses.set(liste.filter((a) => a.user?.iduser === profil.iduser)),
      error: () => this.adresses.set([]),
    });
  }
}
