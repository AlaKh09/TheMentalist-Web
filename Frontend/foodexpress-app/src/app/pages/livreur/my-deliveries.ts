import { DatePipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatButtonToggleModule } from '@angular/material/button-toggle';
import { MatIconModule } from '@angular/material/icon';
import { firstValueFrom } from 'rxjs';
import { AuthService } from '../../core/auth/auth.service';
import { LivreurCourantService } from '../../core/auth/livreur-courant.service';
import { NotificationService } from '../../core/notification.service';
import { LivraisonResponse, Livreur, UserResponse } from '../../models';
import { LivraisonService } from '../../services/livraison.service';
import { EmptyState } from '../../shared/components/empty-state';
import { Loading } from '../../shared/components/loading';
import { StatusBadge } from '../../shared/components/status-badge';
import { LibellePipe } from '../../shared/pipes/libelle.pipe';

@Component({
  selector: 'fx-my-deliveries',
  imports: [RouterLink, DatePipe, MatButtonModule, MatButtonToggleModule, MatIconModule, Loading, EmptyState, StatusBadge, LibellePipe],
  template: `
    <div class="page">
      <div class="page-titre">
        <div>
          <h1><mat-icon>delivery_dining</mat-icon>Mes livraisons</h1>
          @if (livreur(); as l) {
            <p>Livreur n° {{ l.id }} · {{ l.typeVehicule | libelle }} · {{ l.disponible ? 'Disponible' : 'Non disponible' }}</p>
          }
        </div>
        @if (!auth.estAdmin()) {
          <button mat-flat-button (click)="basculer()" [disabled]="action()">
            <mat-icon>{{ livreur()?.disponible ? 'pause_circle' : 'check_circle' }}</mat-icon>{{ livreur()?.disponible ? 'Je ne suis pas disponible' : 'Je suis disponible' }}
          </button>
        }
        <button mat-stroked-button (click)="charger()"><mat-icon>refresh</mat-icon>Actualiser</button>
      </div>

      @if (chargement()) {
        <fx-chargement />
      } @else if (!livreur() && !auth.estAdmin()) {
        <fx-vide icone="person_off" [message]="messageSansLivreur()" />
      } @else {
        <mat-button-toggle-group [value]="filtre()" (change)="filtre.set($event.value)" class="filtre">
          <mat-button-toggle value="actives">En cours ({{ actives().length }})</mat-button-toggle>
          <mat-button-toggle value="toutes">Toutes ({{ mesLivraisons().length }})</mat-button-toggle>
        </mat-button-toggle-group>

        <div class="grille">
          @for (l of affichees(); track l.id) {
            <article class="carte livraison" [class.active]="l.statut === 'EN_COURS'">
              <div class="entete">
                <h3>Livraison n° {{ l.id }}</h3>
                <fx-statut [statut]="l.statut" />
              </div>
              <p><mat-icon>receipt_long</mat-icon>Commande n° {{ l.commandeId }}</p>
              @if (l.dateAffectation) {
                <p><mat-icon>assignment_ind</mat-icon>Affectée le {{ l.dateAffectation | date: 'dd/MM HH:mm' }}</p>
              }
              @if (l.dateLivraison) {
                <p><mat-icon>check_circle</mat-icon>Livrée le {{ l.dateLivraison | date: 'dd/MM HH:mm' }}</p>
              }
              <div class="ligne-actions">
                @if (l.statut === 'ASSIGNEE') {
                  <button mat-flat-button (click)="demarrer(l)" [disabled]="action()"><mat-icon>play_arrow</mat-icon>Démarrer</button>
                }
                @if (l.statut === 'EN_COURS') {
                  <button mat-flat-button class="btn-vert" (click)="terminer(l)" [disabled]="action()"><mat-icon>done_all</mat-icon>Terminer</button>
                }
                <a mat-button [routerLink]="['/commandes', l.commandeId]">Voir la commande</a>
              </div>
            </article>
          } @empty {
            <fx-vide icone="local_shipping" message="Aucune livraison pour le moment" />
          }
        </div>
      }
    </div>
  `,
  styles: `
    .filtre { margin-bottom: 1.25rem; }
    .livraison { display: flex; flex-direction: column; gap: 0.3rem; border-left: 4px solid var(--fx-bordure); }
    .livraison.active { border-left-color: var(--fx-rouge); }
    .entete { display: flex; justify-content: space-between; align-items: center; }
    .entete h3 { margin: 0; }
    .livraison p { display: flex; align-items: center; gap: 0.4rem; margin: 0.15rem 0; font-size: 0.9rem; }
    .livraison p mat-icon { font-size: 18px; width: 18px; height: 18px; color: var(--fx-rouge); }
    .ligne-actions { margin-top: 0.6rem; }
  `,
})
export class MyDeliveriesPage {
  protected readonly auth = inject(AuthService);
  private readonly livreurCourant = inject(LivreurCourantService);
  private readonly livraisonService = inject(LivraisonService);
  private readonly notification = inject(NotificationService);

  protected readonly chargement = signal(true);
  protected readonly action = signal(false);
  protected readonly profil = signal<UserResponse | null>(null);
  protected readonly livreur = signal<Livreur | null>(null);
  private readonly livraisons = signal<LivraisonResponse[]>([]);
  protected readonly filtre = signal<'actives' | 'toutes'>('actives');

  protected readonly mesLivraisons = computed(() => {
    const id = this.livreur()?.id;
    return this.livraisons()
      .filter((l) => this.auth.estAdmin() || l.livreur?.id === id)
      .sort((a, b) => (b.dateCreation ?? '').localeCompare(a.dateCreation ?? ''));
  });
  protected readonly actives = computed(() => this.mesLivraisons().filter((l) => l.statut === 'ASSIGNEE' || l.statut === 'EN_COURS'));
  protected readonly affichees = computed(() => (this.filtre() === 'actives' ? this.actives() : this.mesLivraisons()));
  protected readonly messageSansLivreur = computed(() =>
    this.profil()
      ? `Aucun profil livreur n'est associé à votre compte (Livreur.clientid = ${this.profil()!.iduser} dans livraison-service).`
      : 'Impossible de charger votre profil (user-service indisponible).',
  );

  constructor() {
    this.charger();
  }

  protected async charger(): Promise<void> {
    this.chargement.set(true);
    try {
      if (this.auth.estAdmin()) {
        this.livraisons.set(await firstValueFrom(this.livraisonService.lister()));
        return;
      }
      const { profil, livreur } = await this.livreurCourant.trouver();
      this.profil.set(profil);
      this.livreur.set(livreur);
      if (livreur) this.livraisons.set(await firstValueFrom(this.livraisonService.lister()));
    } catch {
      // message affiché par l'intercepteur
    } finally {
      this.chargement.set(false);
    }
  }

  protected basculer(): void {
    this.action.set(true);
    this.livraisonService.changerDisponibilite(this.livreur()?.disponible ? 'INDISPONIBLE' : 'DISPONIBLE').subscribe({
      next: (l) => {
        this.livreur.set(l);
        this.action.set(false);
        this.notification.succes(l.disponible ? 'Vous êtes disponible' : 'Vous n’êtes plus disponible');
        void this.charger();
      },
      error: () => this.action.set(false),
    });
  }

  protected demarrer(l: LivraisonResponse): void {
    this.executer(this.livraisonService.demarrer(l.id), `Livraison n° ${l.id} démarrée`);
  }

  protected terminer(l: LivraisonResponse): void {
    this.executer(this.livraisonService.terminer(l.id), `Livraison n° ${l.id} terminée`);
  }

  private executer(appel: ReturnType<LivraisonService['demarrer']>, succes: string): void {
    this.action.set(true);
    appel.subscribe({
      next: (maj) => {
        this.livraisons.update((liste) => liste.map((x) => (x.id === maj.id ? maj : x)));
        this.notification.succes(succes);
        this.action.set(false);
      },
      error: () => this.action.set(false),
    });
  }
}
