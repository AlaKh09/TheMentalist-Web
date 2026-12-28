import { Component, computed, inject, signal } from '@angular/core';
import { CommandeResponse, LivraisonResponse, RestaurantResponse } from '../../models';
import { CommandeService } from '../../services/commande.service';
import { LivraisonService } from '../../services/livraison.service';
import { RestaurantService } from '../../services/restaurant.service';
import { PrixPipe } from '../../shared/pipes/prix.pipe';

interface Ligne { nom: string; nombre: number; total: number; part: number }

@Component({
  selector: 'fx-revenus',
  imports: [PrixPipe],
  template: `
    <div class="page">
      <div class="page-titre">
        <div>
          <h1>Rentrées totales</h1>
          <p>Commandes livrées : 70 % restaurants, 25 % application, 5 % livreurs</p>
        </div>
        <h2>{{ total() | prix }}</h2>
      </div>
      <p>Restaurants : <strong>{{ total() * 0.7 | prix }}</strong> · Application : <strong>{{ total() * 0.25 | prix }}</strong> ·
        Livreurs : <strong>{{ total() * 0.05 | prix }}</strong></p>
      @for (b of blocs(); track b.titre) {
        <div class="carte bloc">
          <h2>{{ b.titre }}</h2>
          @for (l of b.lignes; track l.nom) {
            <div class="ligne-revenu">
              <strong>{{ l.nom }}</strong>
              <span>{{ l.nombre }} commande(s) · total {{ l.total | prix }} · revenu <strong>{{ l.part | prix }}</strong></span>
              <div class="barre"><div [style.width.%]="b.max ? (l.part / b.max) * 100 : 0"></div></div>
            </div>
          } @empty {
            <p>Aucune commande livrée</p>
          }
        </div>
      }
    </div>
  `,
  styles: `
    .bloc { padding: 1rem; margin-bottom: 1rem; }
    .ligne-revenu { display: grid; gap: 0.25rem; margin-bottom: 0.9rem; }
    .barre { height: 10px; border-radius: 5px; background: rgba(128, 128, 128, 0.25); }
    .barre div { height: 100%; border-radius: 5px; background: var(--fx-rouge); }
  `,
})
export class RevenusPage {
  private readonly commandes = signal<CommandeResponse[]>([]);
  private readonly livraisons = signal<LivraisonResponse[]>([]);
  private readonly restaurants = signal<RestaurantResponse[]>([]);
  private readonly livrees = computed(() => this.commandes().filter((c) => c.statut === 'LIVREE'));
  protected readonly total = computed(() => this.livrees().reduce((t, c) => t + c.montantTotal, 0));
  protected readonly blocs = computed(() => {
    const noms = new Map(this.restaurants().map((r) => [r.id, r.nom]));
    const parResto = this.grouper(this.livrees().map((c) => [noms.get(c.restaurantId) ?? `Restaurant n° ${c.restaurantId}`, c.montantTotal]), 0.7);
    const montants = new Map(this.livrees().map((c) => [c.id, c.montantTotal]));
    const parLivreur = this.grouper(
      this.livraisons()
        .filter((l) => l.statut === 'LIVREE' && montants.has(l.commandeId))
        .map((l) => [`Livreur n° ${l.livreur?.id}`, montants.get(l.commandeId)!]),
      0.05,
    );
    return [
      { titre: 'Revenus par restaurant (70 %)', lignes: parResto, max: parResto[0]?.part ?? 0 },
      { titre: 'Revenus par livreur (5 %)', lignes: parLivreur, max: parLivreur[0]?.part ?? 0 },
    ];
  });

  constructor() {
    inject(CommandeService).lister().subscribe((c) => this.commandes.set(c));
    inject(LivraisonService).lister().subscribe((l) => this.livraisons.set(l));
    inject(RestaurantService).lister().subscribe((r) => this.restaurants.set(r));
  }

  private grouper(paires: (string | number)[][], taux: number): Ligne[] {
    const groupes = new Map<string, Ligne>();
    for (const [nom, montant] of paires as [string, number][]) {
      const g = groupes.get(nom) ?? { nom, nombre: 0, total: 0, part: 0 };
      g.nombre++;
      g.total += montant;
      g.part += montant * taux;
      groupes.set(nom, g);
    }
    return [...groupes.values()].sort((a, b) => b.part - a.part);
  }
}
