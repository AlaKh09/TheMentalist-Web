import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatIconModule } from '@angular/material/icon';
import { MatTooltipModule } from '@angular/material/tooltip';
import { NotificationService } from '../../core/notification.service';
import { ConfirmDialog } from '../../shared/components/confirm-dialog';
import { StatusBadge } from '../../shared/components/status-badge';
import { LibellePipe } from '../../shared/pipes/libelle.pipe';
import { DatePipe } from '@angular/common';
import { Paiement } from '../../models';
import { PaiementService } from '../../services/paiement.service';
import { Colonne, DataTable } from '../../shared/components/data-table';
import { Loading } from '../../shared/components/loading';
import { PrixPipe } from '../../shared/pipes/prix.pipe';

@Component({
  selector: 'fx-admin-payments',
  imports: [RouterLink, MatButtonModule, MatIconModule, MatTooltipModule, DataTable, Loading, PrixPipe, StatusBadge, LibellePipe, DatePipe],
  template: `
    <div class="page">
      <div class="page-titre">
        <div>
          <h1><mat-icon>payments</mat-icon>Paiements</h1>
          <p>Total accepté : <span class="prix">{{ totalAccepte() | prix }}</span></p>
        </div>
      </div>
      @if (chargement()) {
        <fx-chargement />
      } @else {
        <div class="carte">
          <fx-table
            [colonnes]="colonnes"
            [donnees]="lignes()"
            [statuts]="['EN_ATTENTE', 'ACCEPTE', 'REFUSE', 'PAYE', 'REMBOURSE']"
            [actions]="actions"
            messageVide="Aucun paiement"
          />
        </div>
      }
      @if (detail(); as d) {
        <div class="carte detail">
          <div class="entete">
            <h2>Paiement {{ d.id }}</h2>
            <button mat-icon-button (click)="detail.set(null)" aria-label="Fermer"><mat-icon>close</mat-icon></button>
          </div>
          <dl>
            <dt>Statut</dt><dd><fx-statut [statut]="d.statut" /></dd>
            <dt>Commande</dt><dd>n° {{ d.commandeId }}</dd>
            <dt>Client</dt><dd>{{ d.clientId ?? '—' }}</dd>
            <dt>Montant</dt><dd class="prix">{{ d.montant | prix }}</dd>
            <dt>Mode</dt><dd>{{ d.type | libelle }}</dd>
            <dt>Date</dt><dd>{{ d.datePaiement ? (d.datePaiement | date: 'dd/MM/yyyy HH:mm') : '—' }}</dd>
            @if (d.compensation) {
              <dt>Compensation</dt><dd>{{ d.compensation.montant | prix }} — {{ d.compensation.motif ?? '' }}</dd>
            }
          </dl>
        </div>
      }
      <ng-template #actions let-p>
        <button mat-icon-button (click)="voir(p)" matTooltip="Détail"><mat-icon>info</mat-icon></button>
        @if (p.statut === 'EN_ATTENTE') {
          <button mat-stroked-button class="contour-succes" (click)="confirmer(p)"><mat-icon>verified</mat-icon>Confirmer</button>
        }
        <a mat-button [routerLink]="['/commandes', p.commandeId]">Commande<mat-icon iconPositionEnd>arrow_forward</mat-icon></a>
      </ng-template>
    </div>
  `,
  styles: `
    .detail { margin-top: 1.25rem; }
    .entete { display: flex; justify-content: space-between; align-items: center; }
    h2 { font-size: 1.1rem; margin: 0; word-break: break-all; }
    dl { display: grid; grid-template-columns: max-content 1fr; gap: 0.5rem 1.2rem; margin: 1rem 0 0; }
    dt { color: var(--fx-texte-2); }
    dd { margin: 0; }
  `,
})
export class AdminPaymentsPage {
  private readonly paiementService = inject(PaiementService);
  private readonly notification = inject(NotificationService);
  private readonly dialog = inject(MatDialog);
  protected readonly detail = signal<Paiement | null>(null);

  protected readonly colonnes: Colonne[] = [
    { cle: 'id', libelle: 'Identifiant' },
    { cle: 'commandeId', libelle: 'Commande' },
    { cle: 'clientId', libelle: 'Client' },
    { cle: 'montant', libelle: 'Montant', type: 'prix' },
    { cle: 'type', libelle: 'Mode', type: 'enum' },
    { cle: 'datePaiement', libelle: 'Date', type: 'date' },
    { cle: 'compensationMontant', libelle: 'Compensation', type: 'prix' },
    { cle: 'statut', libelle: 'Statut', type: 'statut' },
  ];
  protected readonly chargement = signal(true);
  private readonly paiements = signal<Paiement[]>([]);
  protected readonly lignes = computed(() => this.paiements().map((p) => ({ ...p, compensationMontant: p.compensation?.montant ?? null })));
  protected readonly totalAccepte = computed(() =>
    this.paiements()
      .filter((p) => p.statut === 'ACCEPTE' || p.statut === 'PAYE')
      .reduce((t, p) => t + p.montant, 0),
  );

  constructor() {
    this.paiementService.lister().subscribe({
      next: (liste) => {
        this.paiements.set(liste);
        this.chargement.set(false);
      },
      error: () => this.chargement.set(false),
    });
  }

  protected voir(p: Paiement): void {
    this.paiementService.trouver(p.id).subscribe((d) => this.detail.set(d));
  }

  protected confirmer(p: Paiement): void {
    this.dialog
      .open(ConfirmDialog, {
        data: { titre: 'Confirmer le paiement', message: `Accepter le paiement de la commande n° ${p.commandeId} ?`, confirmer: 'Confirmer' },
      })
      .afterClosed()
      .subscribe((ok) => {
        if (!ok) return;
        this.paiementService.confirmer(p.id).subscribe((maj) => {
          this.paiements.update((liste) => liste.map((x) => (x.id === maj.id ? maj : x)));
          if (this.detail()?.id === maj.id) this.detail.set(maj);
          this.notification.succes('Paiement confirmé : la commande passe à Confirmée');
        });
      });
  }
}
