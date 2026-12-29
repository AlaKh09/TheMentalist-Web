import { DatePipe } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { Component, ElementRef, effect, inject, input, signal, viewChild } from '@angular/core';
import { MatIconModule } from '@angular/material/icon';
import { Subscription, filter, exhaustMap, timer, EMPTY, catchError } from 'rxjs';
import { silencieux } from '../../core/interceptors/http-context';

interface Discussion {
  ouverte: boolean;
  messages: { id: number; texte: string; dateEnvoi: string; moi: boolean }[];
}

@Component({
  selector: 'fx-delivery-chat',
  imports: [DatePipe, MatIconModule],
  templateUrl: './delivery-chat.html',
  styleUrl: './delivery-chat.scss',
})
export class DeliveryChat {
  readonly commande = input.required<number>();
  readonly client = input.required<boolean>();
  private readonly http = inject(HttpClient);
  private readonly fil = viewChild<ElementRef<HTMLElement>>('fil');
  protected readonly discussion = signal<Discussion | null>(null);
  protected readonly erreur = signal('');
  protected readonly envoi = signal(false);
  protected readonly brouillon = signal('');
  protected readonly nouveaux = signal(0);
  private version = 0;
  private requete?: Subscription;

  constructor() {
    effect((cleanup) => {
      const url = this.url();
      this.discussion.set(null);
      this.brouillon.set('');
      this.erreur.set('');
      this.nouveaux.set(0);
      this.envoi.set(false);
      const suivi = timer(0, 3000).pipe(
        exhaustMap(() => {
          if (this.envoi() || this.discussion()?.ouverte === false || document.hidden) return EMPTY;
          const version = this.version;
          return this.http.get<Discussion | null>(url, silencieux()).pipe(
            filter(() => version === this.version),
            catchError(e => {
              if (version === this.version) {
                if ([401, 403, 404].includes(e.status)) this.discussion.set(null);
                this.erreur.set(e.status === 403 ? 'Conversation réservée au client et au livreur assigné.' : 'Connexion interrompue. Nouvelle tentative en cours…');
              }
              return EMPTY;
            }),
          );
        }),
      ).subscribe(d => {
        if (this.envoi()) return;
        if (!this.erreur().startsWith('Message non envoyé')) this.erreur.set('');
        this.afficher(d);
      });
      cleanup(() => {
        suivi.unsubscribe();
        this.requete?.unsubscribe();
      });
    });
  }

  private url() { return '/api/livraisons/commande/' + this.commande() + '/messages'; }

  protected envoyer() {
    const texte = this.brouillon().trim();
    if (!texte || !this.discussion()?.ouverte || this.envoi()) return;
    this.version++;
    this.envoi.set(true);
    this.requete = this.http.post<Discussion>(this.url(), { texte }, silencieux()).subscribe({
      next: d => {
        this.envoi.set(false);
        this.brouillon.set('');
        this.erreur.set('');
        this.discussion.set(d);
        this.defiler();
      },
      error: e => {
        this.envoi.set(false);
        this.erreur.set(e.status === 409 ? 'Conversation terminée.' : 'Message non envoyé. Réessayez.');
      },
    });
  }

  private afficher(d: Discussion | null) {
    const precedent = this.discussion();
    const dernier = precedent?.messages.at(-1)?.id ?? 0;
    this.discussion.set(d);
    if (!d || dernier === d.messages.at(-1)?.id) return;
    if (!precedent || this.enBas()) this.defiler();
    else this.nouveaux.update(n => n + d.messages.filter(m => !m.moi && m.id > dernier).length);
  }

  protected enBas() {
    const el = this.fil()?.nativeElement;
    return !el || el.scrollHeight - el.scrollTop - el.clientHeight < 36;
  }

  protected defiler() {
    this.nouveaux.set(0);
    requestAnimationFrame(() => {
      const el = this.fil()?.nativeElement;
      if (el) el.scrollTop = el.scrollHeight;
    });
  }
}
