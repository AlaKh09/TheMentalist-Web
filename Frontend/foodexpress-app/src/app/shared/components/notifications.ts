import { A11yModule } from '@angular/cdk/a11y';
import { DatePipe } from '@angular/common';
import { OverlayModule } from '@angular/cdk/overlay';
import { HttpClient } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { Router } from '@angular/router';
import { EMPTY, Subject, catchError, merge, switchMap, timer } from 'rxjs';
import { silencieux } from '../../core/interceptors/http-context';

interface Alerte {
  id: number;
  type: string;
  texte: string;
  commandeId: number | null;
  creation: string;
  lue: boolean;
}
interface Boite { notifications: Alerte[]; nonLues: number; suite: boolean; }

@Component({
  selector: 'fx-notifications',
  imports: [A11yModule, OverlayModule, MatButtonModule, MatIconModule, DatePipe],
  template: `
    <button mat-icon-button cdkOverlayOrigin #origin="cdkOverlayOrigin" #trigger
      [attr.aria-expanded]="ouvert()" aria-haspopup="dialog"
      [attr.aria-label]="'Notifications, ' + total() + ' non lues'" (click)="ouvrir()">
      <mat-icon>notifications</mat-icon>
      @if (total()) { <span class="compteur">{{total() > 99 ? '99+' : total()}}</span> }
    </button>
    <ng-template cdkConnectedOverlay [cdkConnectedOverlayOrigin]="origin"
      [cdkConnectedOverlayOpen]="ouvert()" [cdkConnectedOverlayHasBackdrop]="true"
      cdkConnectedOverlayBackdropClass="cdk-overlay-transparent-backdrop"
      [cdkConnectedOverlayPush]="true" [cdkConnectedOverlayViewportMargin]="10" [cdkConnectedOverlayOffsetY]="8"
      (backdropClick)="ouvert.set(false)" (detach)="ouvert.set(false)"
      (overlayKeydown)="$event.key === 'Escape' && fermer(trigger)">
      <section cdkTrapFocus [cdkTrapFocusAutoCapture]="true" role="dialog" aria-label="Notifications" (keydown.escape)="fermer(trigger)">
        <header><h2>Notifications</h2>
          <button mat-icon-button aria-label="Fermer" (click)="fermer(trigger)"><mat-icon>close</mat-icon></button>
        </header>
        <div class="outils">
          <span aria-live="polite">{{total()}} non {{total() === 1 ? 'lue' : 'lues'}}</span>
          <button type="button" [disabled]="!total()" (click)="toutLire()">Tout marquer comme lu</button>
        </div>
        @if (erreur()) { <p role="status">Actualisation impossible. Nouvelle tentative automatique…</p> }
        <div class="liste">
          @for (n of items(); track n.id) {
            <button class="ligne" [class.neuve]="!n.lue" (click)="consulter(n)">
              <mat-icon>{{icones[n.type] || 'notifications'}}</mat-icon>
              <span>{{ n.texte }}<small>{{n.creation | date:'dd/MM à HH:mm'}}{{n.lue ? '' : ' · Non lue'}}</small></span>
            </button>
          } @empty {
            @if (!erreur()) {
              <p>{{charge() ? 'Vous n’avez pas encore de notification.' : 'Chargement…'}}</p>
            }
          }
          @if (suite()) { <button class="plus" [disabled]="attente()" (click)="plus()">Afficher la suite</button> }
        </div>
      </section>
    </ng-template>
  `,
  styles: `
    :host {display:inline-flex;position:relative}
    .compteur {position:absolute;right:0;top:1px;background:#de0019;color:white;min-width:18px;padding:0 4px;border-radius:12px;font:700 11px/18px Arial}
    section {width:min(390px,calc(100vw - 24px));color:var(--fx-texte);background:var(--fx-carte);border:1px solid var(--fx-bordure);border-radius:18px;box-shadow:0 16px 48px #0004;overflow:hidden}
    header,.outils {display:flex;justify-content:space-between;align-items:center;padding:10px 16px}
    h2 {font-size:1.12rem;margin:0}
    .outils {padding-top:0;font-size:.8rem;color:var(--fx-texte-2)}
    button:not([mat-icon-button]) {border:0;background:transparent;cursor:pointer;font:inherit;color:inherit}
    .outils button:not(:disabled),.plus {color:var(--fx-rose)!important;font-weight:600!important}
    button:disabled {opacity:.55}
    .liste {max-height:min(55dvh,440px);overflow:auto}
    .liste .ligne {display:flex;gap:13px;align-items:flex-start;text-align:left;width:100%;padding:15px 17px;font-size:.91rem;line-height:1.45;border-top:1px solid var(--fx-bordure)}
    .ligne mat-icon {flex-shrink:0;color:var(--fx-texte-2)}
    .ligne.neuve {background:rgba(231,0,19,.07);font-weight:600}
    .ligne.neuve mat-icon {color:var(--fx-rose)}
    .liste .ligne:hover {background:rgba(150,150,150,.14)}
    small {display:block;margin-top:5px;font-weight:400;color:var(--fx-texte-2)}
    p,.plus {display:block;padding:18px;margin:auto;text-align:center;font-size:.9rem}
  `,
})
export class Notifications {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);
  private readonly url = '/api/User/me/notifications';
  private readonly actualiser = new Subject<void>();
  protected readonly ouvert = signal(false);
  protected readonly charge = signal(false);
  protected readonly erreur = signal(false);
  protected readonly attente = signal(false);
  protected readonly total = signal(0);
  protected readonly suite = signal(false);
  protected readonly items = signal<Alerte[]>([]);
  protected readonly icones: Record<string,string> = {
    'livraison.assignee':'delivery_dining', 'livraison.demarree':'two_wheeler',
    'livraison.terminee':'task_alt', 'paiement.accepte':'payments',
    'paiement.refuse':'credit_card_off', 'commande.annulee':'cancel', 'portefeuille.bloque':'lock',
  };

  constructor() {
    merge(timer(0, 10000), this.actualiser).pipe(
      switchMap(() => this.http.get<Boite>(this.url, silencieux()).pipe(
        catchError(() => { this.erreur.set(true); return EMPTY; }),
      )),
      takeUntilDestroyed(),
    ).subscribe(data => {
      const old = this.items();
      const last = data.notifications.at(-1)?.id;
      const extra = this.ouvert() && old.length > 20 && last ? old.filter(n => n.id < last) : [];
      this.items.set([...data.notifications, ...extra]);
      if (!extra.length) this.suite.set(data.suite);
      this.total.set(data.nonLues);
      this.charge.set(true);
      this.erreur.set(false);
    });
  }

  protected ouvrir(): void {
    this.ouvert.set(true);
    this.actualiser.next();
  }

  protected fermer(trigger: { focus(): void }): void {
    this.ouvert.set(false);
    trigger.focus();
  }

  protected plus(): void {
    const avant = this.items().at(-1)?.id;
    if (!avant || this.attente()) return;
    this.attente.set(true);
    this.http.get<Boite>(this.url, { params: {avant} }).subscribe({
      next: data => {
        this.items.update(list => [...list, ...data.notifications]);
        this.suite.set(data.suite);
        this.attente.set(false);
      },
      error: () => this.attente.set(false),
    });
  }

  protected toutLire(): void {
    const jusquA = this.items()[0]?.id;
    if (!jusquA) return;
    this.http.patch(this.url + '/lire', {}, {params: {jusquA}}).subscribe(() => {
      this.items.update(rows => rows.map(n => n.id <= jusquA ? {...n, lue:true} : n));
      this.actualiser.next();
    });
  }

  protected consulter(n: Alerte): void {
    const ouvrir = () => {
      this.ouvert.set(false);
      void this.router.navigate(n.commandeId ? ['/commandes', n.commandeId] : ['/livreur/portefeuille']);
    };
    if (n.lue) return ouvrir();
    this.http.patch(this.url + '/' + n.id + '/lire', {}).subscribe(() => {
      this.actualiser.next();
      ouvrir();
    });
  }
}
