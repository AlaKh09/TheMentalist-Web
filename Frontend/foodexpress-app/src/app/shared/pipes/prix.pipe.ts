import { Pipe, PipeTransform } from '@angular/core';

const FORMAT = new Intl.NumberFormat('fr-FR', { minimumFractionDigits: 3, maximumFractionDigits: 3 });

/** Montant en dinars tunisiens : 12,500 DT */
@Pipe({ name: 'prix' })
export class PrixPipe implements PipeTransform {
  transform(valeur: number | null | undefined): string {
    return valeur == null ? '—' : `${FORMAT.format(valeur)} DT`;
  }
}
