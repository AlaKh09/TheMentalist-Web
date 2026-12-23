import { Component, computed, input } from '@angular/core';
import { LibellePipe } from '../pipes/libelle.pipe';

const COULEURS: Record<string, string> = {
  CREEE: 'gris',
  CONFIRMEE: 'bleu',
  EN_LIVRAISON: 'orange',
  LIVREE: 'vert',
  ANNULEE: 'rouge',
  EN_ATTENTE: 'gris',
  ASSIGNEE: 'bleu',
  EN_COURS: 'orange',
  ACCEPTE: 'vert',
  PAYE: 'vert',
  REFUSE: 'rouge',
  REFUSEE: 'rouge',
  REMBOURSE: 'violet',
  OUVERT: 'vert',
  FERME: 'rouge',
  EN_ATTENTE_VALIDATION: 'orange',
  DISPONIBLE: 'vert',
  INDISPONIBLE: 'gris',
  RUPTURE_DE_STOCK: 'orange',
  ACTIF: 'vert',
  BLOQUE: 'rouge',
};

/** Badge de statut lisible sur fond noir (texte clair sur fond teinté + bordure) */
@Component({
  selector: 'fx-statut',
  imports: [LibellePipe],
  template: `<span [class]="'badge badge-' + couleur()">{{ statut() | libelle }}</span>`,
  styles: `
    .badge {
      display: inline-flex;
      align-items: center;
      padding: 0.2rem 0.7rem;
      border-radius: 999px;
      font-size: 0.78rem;
      font-weight: 600;
      white-space: nowrap;
      border: 1px solid;
    }
    .badge-gris { background: #262626; color: #e5e5e5; border-color: #4a4a4a; }
    .badge-bleu { background: rgba(59, 130, 246, 0.16); color: #93c5fd; border-color: rgba(147, 197, 253, 0.45); }
    .badge-orange { background: rgba(249, 115, 22, 0.16); color: #fdba74; border-color: rgba(253, 186, 116, 0.45); }
    .badge-vert { background: rgba(34, 197, 94, 0.15); color: #86efac; border-color: rgba(134, 239, 172, 0.45); }
    .badge-rouge { background: rgba(231, 0, 19, 0.2); color: #ffb3ba; border-color: rgba(255, 77, 94, 0.55); }
    .badge-violet { background: rgba(139, 92, 246, 0.18); color: #c4b5fd; border-color: rgba(196, 181, 253, 0.45); }
  `,
})
export class StatusBadge {
  readonly statut = input<string | null | undefined>();
  protected readonly couleur = computed(() => COULEURS[this.statut() ?? ''] ?? 'gris');
}
