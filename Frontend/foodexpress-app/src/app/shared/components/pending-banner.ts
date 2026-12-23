import { Component, computed, inject } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { AuthService } from '../../core/auth/auth.service';
import { LibellePipe } from '../pipes/libelle.pipe';

/** Bandeau sous la navbar pour un compte sans rôle : en attente, refusé, ou validé (à reconnecter) */
@Component({
  selector: 'fx-bandeau-compte',
  imports: [MatButtonModule, MatIconModule],
  template: `
    @if (auth.compteValide()) {
      <div class="bandeau valide" role="status">
        <mat-icon>verified</mat-icon>
        <span>Votre compte est validé : reconnectez-vous pour activer votre rôle</span>
        <button mat-flat-button (click)="auth.reconnexion()"><mat-icon>login</mat-icon>Se reconnecter</button>
      </div>
    } @else if (auth.demandeRefusee()) {
      <div class="bandeau refuse" role="status">
        <mat-icon>block</mat-icon>
        <span>Votre demande a été refusée</span>
      </div>
    } @else if (auth.enAttente()) {
      <div class="bandeau attente" role="status">
        <mat-icon>hourglass_top</mat-icon>
        <span>Votre compte {{ typeDemande() }} est en attente de validation par l'administrateur</span>
      </div>
    }
  `,
  styles: `
    .bandeau {
      display: flex;
      align-items: center;
      justify-content: center;
      flex-wrap: wrap;
      gap: 0.6rem;
      padding: 0.7rem 1rem;
      border-bottom: 1px solid var(--fx-bordure);
      font-weight: 500;
      text-align: center;
    }
    .attente { background: rgba(249, 115, 22, 0.14); color: #fdba74; }
    .refuse { background: rgba(231, 0, 19, 0.18); color: #ffb3ba; }
    .valide { background: rgba(34, 197, 94, 0.14); color: #86efac; }
  `,
})
export class PendingBanner {
  protected readonly auth = inject(AuthService);
  private readonly libelle = new LibellePipe();
  /** « Client », « Restaurateur », « Livreur » (en minuscules dans la phrase) */
  protected readonly typeDemande = computed(() => {
    const r = this.auth.profil()?.roleDemande;
    return r ? this.libelle.transform(r).toLowerCase() : '';
  });
}
