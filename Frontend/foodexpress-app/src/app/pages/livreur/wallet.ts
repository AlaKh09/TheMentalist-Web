import { HttpErrorResponse } from '@angular/common/http';
import { DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { MatIconModule } from '@angular/material/icon';
import { firstValueFrom } from 'rxjs';
import { AuthService } from '../../core/auth/auth.service';
import { LivreurCourantService } from '../../core/auth/livreur-courant.service';
import { GainsResponse, PortefeuilleResponse, TransactionResponse } from '../../models';
import { PortefeuilleService } from '../../services/portefeuille.service';
import { EmptyState } from '../../shared/components/empty-state';
import { Loading } from '../../shared/components/loading';
import { LibellePipe } from '../../shared/pipes/libelle.pipe';
import { PrixPipe } from '../../shared/pipes/prix.pipe';

@Component({
  selector: 'fx-wallet',
  imports: [DatePipe, MatIconModule, Loading, EmptyState, PrixPipe, LibellePipe],
  template: `
    <div class="page">
      <div class="page-titre">
        <div>
          <h1><mat-icon>account_balance_wallet</mat-icon>Mon portefeuille</h1>
          <p>Vos espèces et vos gains</p>
        </div>
      </div>

      @if (chargement()) {
        <fx-chargement />
      } @else if (message()) {
        <fx-vide icone="account_balance_wallet" [message]="message()!" />
      } @else if (portefeuille(); as p) {
        <div class="carte" style="margin-bottom: 1rem">
          @if (p.bloque) {
            <p><strong>Compte bloqué : versez vos espèces à l’administrateur pour recevoir de nouvelles livraisons.</strong></p>
          }
          <p>Remarque : versez les espèces avant qu’elles atteignent 500 DT. À partir de 500 DT, votre compte est bloqué.</p>
        </div>
        <div class="stats">
          <div class="carte stat principal">
            <span>Portefeuille (espèces à verser)</span>
            <strong>{{ p.especes | prix }}</strong>
          </div>
          <div class="carte stat">
            <span>Gains disponibles</span>
            <strong>{{ p.solde | prix }}</strong>
          </div>
          <div class="carte stat">
            <span>Total des gains</span>
            <strong>{{ gains()?.totalGains ?? 0 | prix }}</strong>
          </div>
          <div class="carte stat">
            <span>Livraisons rémunérées</span>
            <strong>{{ gains()?.nombreLivraisons ?? 0 }}</strong>
          </div>
        </div>

        <section class="carte">
          <h2>Historique</h2>
          @for (t of transactions(); track t.id) {
            <div class="transaction">
              <mat-icon [class]="t.montant >= 0 ? 'plus' : 'moins'">{{ icone(t) }}</mat-icon>
              <div class="libelle">
                <strong>{{ t.type | libelle }}</strong>
                <small class="texte-gris">
                  {{ t.description || (t.livraisonId ? 'Livraison n° ' + t.livraisonId : '') }} · {{ t.dateTransaction | date: 'dd/MM/yyyy HH:mm' }}
                </small>
              </div>
              <span [class]="t.montant >= 0 ? 'plus' : 'moins'">{{ t.montant >= 0 ? '+' : '' }}{{ t.montant | prix }}</span>
            </div>
          } @empty {
            <fx-vide icone="receipt" message="Aucune transaction pour le moment" />
          }
        </section>
      }
    </div>
  `,
  styles: `
    .stats { display: grid; grid-template-columns: repeat(auto-fit, minmax(220px, 1fr)); gap: 1rem; margin-bottom: 1.25rem; }
    .stat { display: flex; flex-direction: column; gap: 0.3rem; }
    .stat span { color: var(--fx-texte-2); }
    .stat strong { font-size: 1.6rem; }
    .principal { background: linear-gradient(135deg, #e70013, #8a000b); color: #fff; border-color: #e70013; }
    .principal span { color: rgba(255, 255, 255, 0.85); }
    .transaction { display: flex; align-items: center; gap: 0.8rem; padding: 0.7rem 0; border-bottom: 1px solid var(--fx-bordure); }
    .libelle { flex: 1; display: flex; flex-direction: column; }
    .plus { color: #86efac; font-weight: 600; }
    .moins { color: var(--fx-rouge-clair); font-weight: 600; }
  `,
})
export class WalletPage {
  private readonly auth = inject(AuthService);
  private readonly livreurCourant = inject(LivreurCourantService);
  private readonly portefeuilleService = inject(PortefeuilleService);

  protected readonly chargement = signal(true);
  protected readonly message = signal<string | null>(null);
  protected readonly portefeuille = signal<PortefeuilleResponse | null>(null);
  protected readonly transactions = signal<TransactionResponse[]>([]);
  protected readonly gains = signal<GainsResponse | null>(null);

  constructor() {
    void this.charger();
  }

  protected icone(t: TransactionResponse): string {
    return t.type === 'GAIN_LIVRAISON' ? 'add_circle' : t.type === 'RETRAIT' ? 'remove_circle' : 'tune';
  }

  private async charger(): Promise<void> {
    try {
      if (this.auth.estAdmin() && !this.auth.estLivreur()) {
        this.message.set('Page réservée aux livreurs.');
        return;
      }
      const { profil, livreur } = await this.livreurCourant.trouver();
      if (!profil) {
        this.message.set('Impossible de charger votre profil (user-service indisponible).');
        return;
      }
      if (!livreur) {
        this.message.set(`Aucun profil livreur n'est associé à votre compte (Livreur.clientid = ${profil.iduser}).`);
        return;
      }
      // Le portefeuille est indexé par l'id de l'entité Livreur (celui des événements de livraison)
      const portefeuille = await firstValueFrom(this.portefeuilleService.trouver(livreur.id));
      this.portefeuille.set(portefeuille);
      const [transactions, gains] = await Promise.all([
        firstValueFrom(this.portefeuilleService.transactions(livreur.id)),
        firstValueFrom(this.portefeuilleService.gains(livreur.id)),
      ]);
      this.transactions.set([...transactions].sort((a, b) => b.dateTransaction.localeCompare(a.dateTransaction)));
      this.gains.set(gains);
    } catch (err) {
      if (err instanceof HttpErrorResponse && err.status === 404) {
        this.message.set("Vous n'avez pas encore de portefeuille : il sera créé à votre première livraison terminée.");
      } else if (!this.portefeuille()) {
        this.message.set('Portefeuille indisponible pour le moment.');
      }
    } finally {
      this.chargement.set(false);
    }
  }
}
