import { DatePipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AideService, Compensation } from '../../services/aide.service';
import { PrixPipe } from '../../shared/pipes/prix.pipe';

@Component({
  selector: 'fx-compensations',
  imports: [DatePipe, RouterLink, PrixPipe],
  template: `
    <div class="page">
      <div class="page-titre">
        <div><h1>Compensations sortantes</h1><p>Retirées des gains de l’application</p></div>
        <h2>Total : {{ total() | prix }}</h2>
      </div>
      <div class="carte" style="overflow-x: auto">
        <table style="width: 100%; text-align: left">
          <thead><tr><th>Date</th><th>Client n°</th><th>Commande</th><th>Montant</th></tr></thead>
          <tbody>
            @for (c of liste(); track c.id) {
              <tr>
                <td>{{ c.date | date: 'dd/MM/yyyy HH:mm' }}</td>
                <td>{{ c.clientId }}</td>
                <td><a [routerLink]="['/commandes', c.commandeId]">n° {{ c.commandeId }}</a></td>
                <td>{{ c.montant | prix }}</td>
              </tr>
            } @empty {
              <tr><td colspan="4">Aucune compensation</td></tr>
            }
          </tbody>
        </table>
      </div>
    </div>
  `,
})
export class CompensationsPage {
  protected readonly liste = signal<Compensation[]>([]);
  protected readonly total = computed(() => this.liste().reduce((t, c) => t + c.montant, 0));

  constructor() {
    inject(AideService).compensations().subscribe((c) => this.liste.set(c));
  }
}
