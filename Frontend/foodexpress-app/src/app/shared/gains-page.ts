import { AideService } from '../services/aide.service';
import { DatePipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { CommandeResponse } from '../models';
import { CommandeService } from '../services/commande.service';
import { PrixPipe } from './pipes/prix.pipe';

/** Part gagnée sur chaque commande livrée (taux et titre fournis par la route). */
@Component({
  selector: 'fx-gains',
  imports: [DatePipe, PrixPipe, RouterLink],
  template: `
    <div class="page">
      <div class="page-titre">
        <div>
          <h1>{{ titre }}</h1>
          <p>{{ taux * 100 }} % de chaque commande livrée</p>
        </div>
        <h2>Total : {{ total() - compensations() | prix }}</h2>
      </div>
      <div>
        @if (compensations()) {
          <p>Gains sur commandes : {{ total() | prix }} · Compensations sortantes : -{{ compensations() | prix }}</p>
        }
      </div>
      @if (taux === 0.7) {
        <div class="resumes">
          @for (r of parRestaurant(); track r.id) {
            <div class="carte resume"><span>Restaurant n° {{ r.id }}</span><strong>{{ r.gain | prix }}</strong></div>
          }
        </div>
      }
      <div class="carte">
        <table>
          <thead><tr><th>Commande</th><th>Date</th><th>Restaurant n°</th><th>Montant</th><th>Gain</th></tr></thead>
          <tbody>
            @for (c of livrees(); track c.id) {
              <tr>
                <td><a [routerLink]="['/commandes', c.id]">n° {{ c.id }}</a></td>
                <td>{{ c.dateCreation | date: 'dd/MM/yyyy HH:mm' }}</td>
                <td>{{ c.restaurantId }}</td>
                <td>{{ c.montantTotal | prix }}</td>
                <td><strong>{{ c.montantTotal * taux | prix }}</strong></td>
              </tr>
            } @empty {
              <tr><td colspan="5">Aucune commande livrée</td></tr>
            }
          </tbody>
        </table>
      </div>
    </div>
  `,
  styles: `
    .carte { overflow-x: auto; }
    .resumes { display: flex; flex-wrap: wrap; gap: 1rem; margin-bottom: 1rem; }
    .resume { padding: 1rem 1.5rem; display: grid; }
    table { width: 100%; border-collapse: collapse; }
    th, td { text-align: left; padding: 0.7rem; border-bottom: 1px solid rgba(128, 128, 128, 0.25); }
  `,
})
export class GainsPage {
  private readonly donnees = inject(ActivatedRoute).snapshot.data;
  protected readonly titre = this.donnees['titreGains'] as string;
  protected readonly taux = this.donnees['taux'] as number;
  private readonly commandes = signal<CommandeResponse[]>([]);
  protected readonly livrees = computed(() =>
    this.commandes().filter((c) => c.statut === 'LIVREE').sort((a, b) => a.id - b.id),
  );
  protected readonly total = computed(() => this.livrees().reduce((t, c) => t + c.montantTotal * this.taux, 0));

  protected readonly parRestaurant = computed(() => {
    const gains = new Map<number, number>();
    for (const c of this.livrees()) gains.set(c.restaurantId, (gains.get(c.restaurantId) ?? 0) + c.montantTotal * this.taux);
    return [...gains].map(([id, gain]) => ({ id, gain }));
  });

  protected readonly compensations = signal(0);

  constructor() {
    if (this.taux === 0.25) {
      inject(AideService).compensations().subscribe((l) => this.compensations.set(l.reduce((t, c) => t + c.montant, 0)));
    }
    inject(CommandeService).lister().subscribe((c) => this.commandes.set(c));
  }
}
