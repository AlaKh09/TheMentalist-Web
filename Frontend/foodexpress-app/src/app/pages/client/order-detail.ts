import { DeliveryMap } from './delivery-map';
import { DeliveryChat } from './delivery-chat';
import { AideService } from '../../services/aide.service';
import { HttpClient } from '@angular/common/http';
import { silencieux } from '../../core/interceptors/http-context';
import { DatePipe } from '@angular/common';
import { Component, computed, effect, inject, input, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatDividerModule } from '@angular/material/divider';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatMenuModule } from '@angular/material/menu';
import { MatSelectModule } from '@angular/material/select';
import { MatTooltipModule } from '@angular/material/tooltip';
import { Observable, catchError, firstValueFrom, of } from 'rxjs';
import { AuthService } from '../../core/auth/auth.service';
import { NotificationService } from '../../core/notification.service';
import {
  AnnulationResponse,
  CommandeResponse,
  LigneResponse,
  LivraisonResponse,
  Paiement,
  ProduitResponse,
  RestaurantResponse,
  StatutCommande,
  transitionsPossibles,
} from '../../models';
import { CommandeService } from '../../services/commande.service';
import { LivraisonService } from '../../services/livraison.service';
import { PaiementService } from '../../services/paiement.service';
import { RestaurantService } from '../../services/restaurant.service';
import { ConfirmDialog } from '../../shared/components/confirm-dialog';
import { EmptyState } from '../../shared/components/empty-state';
import { Loading } from '../../shared/components/loading';
import { MotifDialog } from '../../shared/components/motif-dialog';
import { OrderTimeline } from '../../shared/components/order-timeline';
import { StatusBadge } from '../../shared/components/status-badge';
import { LibellePipe } from '../../shared/pipes/libelle.pipe';
import { PrixPipe } from '../../shared/pipes/prix.pipe';

/** Détail d'une commande (client, restaurateur, livreur, admin : actions selon le rôle) */
@Component({
  selector: 'fx-order-detail',
  imports: [
    DeliveryMap,
    DeliveryChat,
    RouterLink,
    DatePipe,
    ReactiveFormsModule,
    MatButtonModule,
    MatIconModule,
    MatMenuModule,
    MatDividerModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    MatTooltipModule,
    Loading,
    EmptyState,
    StatusBadge,
    OrderTimeline,
    PrixPipe,
    LibellePipe,
  ],
  templateUrl: './order-detail.html',
  styleUrl: './order-detail.scss',
})
export class OrderDetailPage {
  readonly id = input.required<string>();

  protected readonly auth = inject(AuthService);
  private readonly commandeService = inject(CommandeService);
  private readonly restaurantService = inject(RestaurantService);
  private readonly paiementService = inject(PaiementService);
  private readonly livraisonService = inject(LivraisonService);
  private readonly notification = inject(NotificationService);
  private readonly dialog = inject(MatDialog);
  private readonly router = inject(Router);

  protected readonly chargement = signal(true);
  protected readonly action = signal(false);
  protected readonly commande = signal<CommandeResponse | null>(null);
  protected readonly restaurant = signal<RestaurantResponse | null>(null);
  protected readonly produits = signal<ProduitResponse[]>([]);
  protected readonly paiement = signal<Paiement | null>(null);
  protected readonly annulation = signal<AnnulationResponse | null>(null);
  protected readonly livraison = signal<LivraisonResponse | null>(null);

  protected readonly ajoutForm = inject(FormBuilder).nonNullable.group({
    produitId: [0, [Validators.required, Validators.min(1)]],
    quantite: [1, [Validators.required, Validators.min(1)]],
  });

  // Règles d'affichage alignées sur SecurityConfig de commande-service
  protected readonly estClientOuAdmin = computed(() => this.auth.aUnRole('CLIENT', 'ADMIN'));
  protected readonly lignesModifiables = computed(() => this.estClientOuAdmin() && this.commande()?.statut === 'CREEE');
  protected readonly peutAnnuler = computed(
    () => this.auth.aUnRole('ADMIN', 'RESTAURATEUR', 'LIVREUR') && !['LIVREE', 'ANNULEE'].includes(this.commande()?.statut ?? ''),
  );
  protected readonly transitions = computed(() => {
    const c = this.commande();
    if (!c || !this.auth.aUnRole('RESTAURATEUR', 'LIVREUR', 'ADMIN')) return [];
    return transitionsPossibles(c.statut).filter((s) => s !== 'ANNULEE');
  });
  /** paiement-service : CLIENT et ADMIN uniquement */
  protected readonly voitPaiement = computed(() => this.estClientOuAdmin());
  protected readonly peutPayer = computed(() => {
    const c = this.commande();
    const p = this.paiement();
    return (
      this.auth.estClient() &&
      c?.modePaiement === 'EN_LIGNE_SIMULE' &&
      c.statut === 'CREEE' &&
      (!p || p.statut === 'EN_ATTENTE')
    );
  });
  protected readonly estAdmin = computed(() => this.auth.estAdmin());
  /** Paiement EN_ATTENTE : l'admin peut le confirmer */
  protected readonly peutConfirmerPaiement = computed(() => this.estAdmin() && this.paiement()?.statut === 'EN_ATTENTE');
  /** Livraison : création si CONFIRMEE sans livraison (restaurateur, admin) */
  protected readonly peutCreerLivraison = computed(
    () => this.auth.aUnRole('ADMIN') && this.commande()?.statut === 'CONFIRMEE' && !this.livraison(),
  );
  protected readonly produitsDisponibles = computed(() => this.produits().filter((p) => p.disponibilite));
  protected readonly retour = computed(() => {
    if (this.auth.estClient()) return '/client/commandes';
    if (this.auth.estAdmin()) return '/admin/commandes';
    if (this.auth.estRestaurateur()) return '/restaurateur/commandes';
    return '/livreur/livraisons';
  });

  constructor() {
    effect(() => {
      this.id();
      this.chargement.set(true);
      this.recharger();
    });
  }

  protected recharger(): void {
    const id = Number(this.id());
    this.commandeService.trouver(id).subscribe({
      next: (c) => {
        const restaurantChange = this.commande()?.restaurantId !== c.restaurantId;
        this.commande.set(c);
        this.chargement.set(false);
        if (restaurantChange) this.chargerRestaurant(c.restaurantId);
        this.chargerAnnexes(c);
      },
      error: () => {
        this.commande.set(null);
        this.chargement.set(false);
      },
    });
  }

  protected changerQuantite(ligne: LigneResponse, quantite: number): void {
    if (quantite < 1) return;
    void this.executer(
      () => this.commandeService.modifierLigne(this.commande()!.id, ligne.id, { produitId: ligne.produitId, quantite }),
      'Quantité mise à jour',
    );
  }

  protected supprimerLigne(ligne: LigneResponse): void {
    this.confirmer('Supprimer la ligne', `Retirer « ${ligne.nomProduit} » de la commande ?`, () =>
      this.executer(() => this.commandeService.supprimerLigne(this.commande()!.id, ligne.id), 'Ligne supprimée'),
    );
  }

  protected async ajouterLigne(): Promise<void> {
    const { produitId, quantite } = this.ajoutForm.getRawValue();
    const ok = await this.executer(
      () => this.commandeService.ajouterLigne(this.commande()!.id, { produitId, quantite }),
      'Produit ajouté',
    );
    if (ok) this.ajoutForm.reset({ produitId: 0, quantite: 1 });
  }

  protected annuler(): void {
    this.dialog
      .open(MotifDialog, { data: { titre: `Annuler la commande n° ${this.commande()!.id}`, confirmer: 'Annuler la commande' } })
      .afterClosed()
      .subscribe((motif?: string) => {
        if (motif) void this.executer(() => this.commandeService.annuler(this.commande()!.id, motif), 'Commande annulée');
      });
  }

  protected modifierMotif(a: AnnulationResponse): void {
    this.dialog
      .open(MotifDialog, { data: { titre: "Modifier le motif d'annulation", valeur: a.motif, confirmer: 'Enregistrer' } })
      .afterClosed()
      .subscribe((motif?: string) => {
        if (motif) void this.executer(() => this.commandeService.modifierMotif(a.commandeId, motif), 'Motif modifié');
      });
  }

  protected changerStatut(statut: StatutCommande): void {
    void this.executer(() => this.commandeService.changerStatut(this.commande()!.id, statut), 'Statut mis à jour');
  }

  /** Paiement en ligne : création si besoin, puis confirmation */
  protected async payer(): Promise<void> {
    const c = this.commande()!;
    this.action.set(true);
    try {
      let p =
        this.paiement() ?? (await firstValueFrom(this.paiementService.creer({ commandeId: c.id, type: 'EN_LIGNE_SIMULE' })));
      if (p.statut === 'EN_ATTENTE') p = await firstValueFrom(this.paiementService.confirmer(p.id));
      this.paiement.set(p);
      this.notification.succes('Paiement accepté : la commande va être confirmée');
      // CONFIRMEE arrive via RabbitMQ : on relit la commande un peu plus tard
      setTimeout(() => this.recharger(), 1500);
    } catch {
      // message affiché par l'intercepteur
    } finally {
      this.action.set(false);
    }
  }

  protected confirmerPaiement(): void {
    const p = this.paiement();
    if (!p) return;
    this.confirmer('Confirmer le paiement', `Passer le paiement de ${p.montant} DT à « Accepté » ?`, () =>
      this.executer(() => this.paiementService.confirmer(p.id), 'Paiement confirmé'),
    );
  }

  protected creerLivraison(livreurId?: number): void {
    void this.executer(() => this.livraisonService.creerPourCommande(this.commande()!.id, livreurId), 'Livraison créée et assignée');
  }

  protected demarrerLivraison(): void {
    void this.executer(() => this.livraisonService.demarrer(this.livraison()!.id), 'Livraison démarrée');
  }

  protected terminerLivraison(): void {
    void this.executer(() => this.livraisonService.terminer(this.livraison()!.id), 'Livraison terminée');
  }

  /** ADMIN : suppression définitive */
  protected supprimer(): void {
    const c = this.commande()!;
    this.confirmer('Supprimer la commande', `Supprimer définitivement la commande n° ${c.id} ?`, () =>
      this.commandeService.supprimer(c.id).subscribe(() => {
        this.notification.succes(`Commande n° ${c.id} supprimée`);
        void this.router.navigateByUrl('/admin/commandes');
      }),
    );
  }

  private chargerRestaurant(restaurantId: number): void {
    this.restaurantService
      .trouver(restaurantId)
      .pipe(catchError(() => of(null)))
      .subscribe((r) => this.restaurant.set(r));
    this.restaurantService
      .produits(restaurantId)
      .pipe(catchError(() => of([] as ProduitResponse[])))
      .subscribe((p) => this.produits.set(p));
  }

  protected readonly disponibles = signal<{ id: number; typeVehicule: string | null }[]>([]);

  private readonly http = inject(HttpClient);
  protected readonly suivi = signal<{ nom: string; telephone: string | null; vehicule: string; photo: string } | null>(null);

  private readonly aide = inject(AideService);
  protected readonly reduction = signal(0);

  private chargerAnnexes(c: CommandeResponse): void {
    this.aide.reduction(c.id).subscribe((r) => this.reduction.set(r.montant));
    if (this.auth.aUnRole('CLIENT', 'ADMIN')) {
      this.http
        .get<{ nom: string; telephone: string | null; vehicule: string; photo: string } | null>(`/api/livraisons/suivi/${c.id}`, silencieux())
        .subscribe({ next: (s) => this.suivi.set(s), error: () => this.suivi.set(null) });
    }
    if (this.auth.estAdmin()) {
      this.livraisonService.livreurs().subscribe((l) => this.disponibles.set(l.filter((v) => v.disponible)));
    }
    if (this.voitPaiement()) {
      this.paiementService
        .parCommande(c.id)
        .pipe(catchError(() => of(null)))
        .subscribe((p) => this.paiement.set(p));
    }
    if (c.statut === 'ANNULEE') {
      this.commandeService
        .annulation(c.id)
        .pipe(catchError(() => of(null)))
        .subscribe((a) => this.annulation.set(a));
    } else {
      this.annulation.set(null);
    }
    // Pas d'endpoint « livraison par commande » : on filtre la liste
    if (!this.auth.aUnRole('ADMIN', 'LIVREUR')) return;
    this.livraisonService
      .lister()
      .pipe(catchError(() => of([] as LivraisonResponse[])))
      .subscribe((liste) => this.livraison.set(liste.find((l) => l.commandeId === c.id) ?? null));
  }

  private confirmer(titre: string, message: string, action: () => unknown): void {
    this.dialog
      .open(ConfirmDialog, { data: { titre, message, confirmer: 'Confirmer', danger: true } })
      .afterClosed()
      .subscribe((ok) => ok && action());
  }

  /** Exécute une action, affiche le succès puis recharge la commande */
  private async executer(requete: () => Observable<unknown>, succes: string): Promise<boolean> {
    this.action.set(true);
    try {
      await firstValueFrom(requete());
      this.notification.succes(succes);
      this.recharger();
      return true;
    } catch {
      return false;
    } finally {
      this.action.set(false);
    }
  }
}
