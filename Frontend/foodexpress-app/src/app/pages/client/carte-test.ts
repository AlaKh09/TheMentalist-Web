import { Component, effect, inject, input, model, output, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { EMPTY, catchError, exhaustMap, firstValueFrom, timer } from 'rxjs';
import { Paiement } from '../../models';
import { PaiementService } from '../../services/paiement.service';
import { PrixPipe } from '../../shared/pipes/prix.pipe';

@Component({
  selector: 'fx-carte-test',
  imports: [ReactiveFormsModule, MatButtonModule, MatIconModule, PrixPipe],
  template: `
    @if (paiement()?.statut === 'EN_ATTENTE' && paiement()?.carteMasquee) {
      <div class="attente" role="status">
        <strong><mat-icon>schedule</mat-icon> Validation en attente</strong>
        Votre premier paiement attend la validation d’un administrateur.
        Vous pouvez retrouver cette demande dans Mes commandes.
        <small>{{ paiement()?.carteMasquee }} · {{ montant() | prix }}</small>
        @if (horsLigne()) { <small>Connexion interrompue. Nouvelle tentative en cours…</small> }
      </div>
    } @else {
      @if (paiement()?.statut === 'REFUSE') {
        <p role="alert">Paiement refusé. Vous pouvez réessayer sur cette commande.</p>
      }
      <div class="saisie" [formGroup]="form">
        <small>Simulation uniquement. N’utilisez jamais de vraies coordonnées bancaires.</small>
        <button type="button" mat-stroked-button (click)="exemple()">Remplir la carte de test</button>
        <label>Titulaire fictif<input formControlName="nom" placeholder="Client Test" autocomplete="off" maxlength="40"></label>
        <label>Numéro de test<input formControlName="numero" inputmode="numeric" maxlength="19" placeholder="4242 4242 4242 4242" autocomplete="off"></label>
        <div class="duo">
          <label>Expiration<input formControlName="date" placeholder="12/39" maxlength="5" autocomplete="off"></label>
          <label>CVV de test<input formControlName="code" placeholder="123" type="password" inputmode="numeric" maxlength="3" autocomplete="off"></label>
        </div>
        @if (form.touched && form.invalid) { <small>Utilisez le numéro de test 4242 répété quatre fois, 12/39 et 123 avec un nom fictif.</small> }
        <button type="button" mat-flat-button class="btn-vert" [disabled]="busy()" (click)="payer()">
          <mat-icon>lock</mat-icon>{{ busy() ? 'Envoi…' : 'Payer' }} {{ montant() | prix }}
        </button>
        <small>Seul le premier paiement nécessite une validation administrative.</small>
      </div>
    }
  `,
  styles: `
    :host,.saisie,label,.attente {display:grid;gap:.65rem;min-width:0}
    label {font-size:.86rem;gap:.25rem}
    input {font:inherit;color:inherit;background:transparent;border:1px solid #8888;border-radius:.6rem;padding:.75rem;width:100%;box-sizing:border-box}
    .duo {display:grid;grid-template-columns:1fr 1fr;gap:.65rem}
    .attente {padding:1rem;border:1px solid #e8a53d66;background:#e8a53d12;border-radius:.9rem}
    strong {display:flex;gap:.4rem;align-items:center}
    small {color:var(--fx-texte-2);line-height:1.5}
    p {color:#eb695d}
  `,
})
export class CarteTest {
  readonly commandeId = input.required<number>();
  readonly montant = input.required<number>();
  readonly paiement = model.required<Paiement | null>();
  readonly accepte = output<void>();
  private readonly service = inject(PaiementService);
  protected readonly busy = signal(false);
  protected readonly horsLigne = signal(false);
  protected readonly form = inject(FormBuilder).nonNullable.group({
    nom: ['', [Validators.required, Validators.pattern(/\S/)]],
    numero: ['', [Validators.required, Validators.pattern(/^(4242 ?){3}4242$/)]],
    date: ['', [Validators.required, Validators.pattern(/^12\/39$/)]],
    code: ['', [Validators.required, Validators.pattern(/^123$/)]],
  });

  constructor() {
    effect((cleanup) => {
      const p = this.paiement();
      if (!p?.carteMasquee || p.statut !== 'EN_ATTENTE' || p.commandeId !== this.commandeId()) return;
      const subscription = timer(3000, 3000).pipe(
        exhaustMap(() => this.service.trouver(p.id).pipe(catchError(() => {
          this.horsLigne.set(true);
          return EMPTY;
        }))),
      ).subscribe(updated => {
        this.horsLigne.set(false);
        if (updated.statut !== 'EN_ATTENTE') this.appliquer(updated);
      });
      cleanup(() => subscription.unsubscribe());
    });
  }

  protected exemple(): void {
    this.form.setValue({ nom: 'Client Test', numero: '4242 4242 4242 4242', date: '12/39', code: '123' });
  }

  private appliquer(p: Paiement): void {
    if (p.commandeId !== this.commandeId()) return;
    this.paiement.set(p);
    if (p.statut === 'ACCEPTE' || p.statut === 'PAYE') this.accepte.emit();
  }

  protected async payer(): Promise<void> {
    if (this.busy()) return;
    if (this.form.invalid) { this.form.markAllAsTouched(); return; }
    this.busy.set(true);
    this.form.reset();
    const commandeId = this.commandeId();
    try {
      const p = this.paiement() ?? await firstValueFrom(this.service.creer({commandeId, type: 'EN_LIGNE_SIMULE'}));
      if (p.commandeId !== commandeId || commandeId !== this.commandeId()) return;
      this.paiement.set(p);
      // Les champs de démonstration restent dans le navigateur.
      this.appliquer(await firstValueFrom(this.service.simuler(p.id)));
    } catch {
      const p = await firstValueFrom(this.service.parCommande(commandeId)).catch(() => null);
      if (p) this.appliquer(p);
    } finally {
      this.busy.set(false);
    }
  }
}
