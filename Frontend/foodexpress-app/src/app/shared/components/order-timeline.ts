import { DatePipe } from '@angular/common';
import { Component, computed, input } from '@angular/core';
import { MatIconModule } from '@angular/material/icon';
import { CommandeResponse, StatutCommande } from '../../models';

interface Etape {
  statut: StatutCommande;
  libelle: string;
  icone: string;
}

const ETAPES: Etape[] = [
  { statut: 'CREEE', libelle: 'Commande créée', icone: 'receipt_long' },
  { statut: 'CONFIRMEE', libelle: 'Confirmée', icone: 'thumb_up' },
  { statut: 'EN_LIVRAISON', libelle: 'En livraison', icone: 'delivery_dining' },
  { statut: 'LIVREE', libelle: 'Livrée', icone: 'home' },
];

/** Timeline de suivi : Créée → Confirmée → En livraison → Livrée (ou Annulée) */
@Component({
  selector: 'fx-timeline',
  imports: [MatIconModule, DatePipe],
  template: `
    <ol class="timeline" [class.annulee]="annulee()">
      @for (etape of etapes; track etape.statut; let i = $index) {
        <li [class.faite]="i <= indexCourant()" [class.courante]="i === indexCourant() && !annulee()">
          <span class="pastille"><mat-icon>{{ etape.icone }}</mat-icon></span>
          <span class="libelle">{{ etape.libelle }}</span>
          @if (i === 0) {
            <small>{{ commande().dateCreation | date: 'dd/MM HH:mm' }}</small>
          }
          @if (etape.statut === 'LIVREE' && commande().dateLivraison) {
            <small>{{ commande().dateLivraison | date: 'dd/MM HH:mm' }}</small>
          }
        </li>
      }
      @if (annulee()) {
        <li class="faite etape-annulee">
          <span class="pastille"><mat-icon>cancel</mat-icon></span>
          <span class="libelle">Annulée</span>
        </li>
      }
    </ol>
  `,
  styles: `
    .timeline {
      list-style: none;
      display: flex;
      gap: 0;
      padding: 0;
      margin: 0;
      overflow-x: auto;
    }
    li {
      flex: 1;
      min-width: 110px;
      display: flex;
      flex-direction: column;
      align-items: center;
      text-align: center;
      position: relative;
      color: var(--fx-texte-2);
      font-size: 0.85rem;
    }
    li::before {
      content: '';
      position: absolute;
      top: 20px;
      left: -50%;
      width: 100%;
      height: 4px;
      background: var(--fx-bordure);
      z-index: 0;
    }
    li:first-child::before { display: none; }
    li.faite::before { background: var(--fx-rouge); }
    .pastille {
      width: 44px;
      height: 44px;
      border-radius: 50%;
      background: var(--fx-carte-2);
      border: 1px solid var(--fx-bordure);
      color: var(--fx-texte-2);
      display: grid;
      place-items: center;
      z-index: 1;
      margin-bottom: 0.4rem;
    }
    li.faite { color: var(--fx-texte); }
    li.faite .pastille { background: var(--fx-rouge); border-color: var(--fx-rouge); color: #fff; }
    li.courante .pastille {
      background: var(--fx-rouge);
      box-shadow: 0 0 0 6px rgba(231, 0, 19, 0.25);
    }
    .libelle { font-weight: 600; }
    small { color: var(--fx-texte-2); }
    li.etape-annulee .pastille { background: #7f0010; border-color: var(--fx-rouge-clair); color: #fff; }
    li.etape-annulee::before { background: #7f0010; }
    li.etape-annulee { color: var(--fx-rouge-clair); }
  `,
})
export class OrderTimeline {
  readonly commande = input.required<CommandeResponse>();
  protected readonly etapes = ETAPES;
  protected readonly annulee = computed(() => this.commande().statut === 'ANNULEE');
  protected readonly indexCourant = computed(() =>
    this.annulee() ? -1 : ETAPES.findIndex((e) => e.statut === this.commande().statut),
  );
}
