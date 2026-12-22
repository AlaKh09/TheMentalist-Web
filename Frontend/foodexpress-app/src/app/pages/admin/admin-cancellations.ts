import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatIconModule } from '@angular/material/icon';
import { MatTooltipModule } from '@angular/material/tooltip';
import { NotificationService } from '../../core/notification.service';
import { MotifDialog } from '../../shared/components/motif-dialog';
import { AnnulationResponse } from '../../models';
import { CommandeService } from '../../services/commande.service';
import { Colonne, DataTable } from '../../shared/components/data-table';
import { Loading } from '../../shared/components/loading';

@Component({
  selector: 'fx-admin-cancellations',
  imports: [RouterLink, MatButtonModule, MatIconModule, MatTooltipModule, DataTable, Loading],
  template: `
    <div class="page">
      <div class="page-titre">
        <h1><mat-icon>cancel</mat-icon>Annulations</h1>
      </div>
      @if (chargement()) {
        <fx-chargement />
      } @else {
        <div class="carte">
          <fx-table [colonnes]="colonnes" [donnees]="annulations()" [actions]="actions" messageVide="Aucune annulation" />
        </div>
      }
      <ng-template #actions let-a>
        <button mat-icon-button (click)="modifier(a)" matTooltip="Modifier le motif"><mat-icon>edit</mat-icon></button>
        <a mat-button [routerLink]="['/commandes', a.commandeId]">Commande<mat-icon iconPositionEnd>arrow_forward</mat-icon></a>
      </ng-template>
    </div>
  `,
})
export class AdminCancellationsPage {
  private readonly commandeService = inject(CommandeService);
  private readonly notification = inject(NotificationService);
  private readonly dialog = inject(MatDialog);

  protected readonly colonnes: Colonne[] = [
    { cle: 'id', libelle: 'N°' },
    { cle: 'commandeId', libelle: 'Commande' },
    { cle: 'motif', libelle: 'Motif' },
    { cle: 'dateAnnulation', libelle: 'Date', type: 'date' },
  ];
  protected readonly chargement = signal(true);
  protected readonly annulations = signal<AnnulationResponse[]>([]);

  constructor() {
    this.commandeService.annulations().subscribe({
      next: (liste) => {
        this.annulations.set(liste);
        this.chargement.set(false);
      },
      error: () => this.chargement.set(false),
    });
  }

  protected modifier(a: AnnulationResponse): void {
    this.dialog
      .open(MotifDialog, { data: { titre: `Motif de l'annulation (commande n° ${a.commandeId})`, valeur: a.motif, confirmer: 'Enregistrer' } })
      .afterClosed()
      .subscribe((motif?: string) => {
        if (!motif) return;
        this.commandeService.modifierMotif(a.commandeId, motif).subscribe((maj) => {
          this.annulations.update((liste) => liste.map((x) => (x.id === maj.id ? maj : x)));
          this.notification.succes('Motif modifié');
        });
      });
  }
}
