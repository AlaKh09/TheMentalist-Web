import { DatePipe } from '@angular/common';
import { Component, DestroyRef, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AideService, Conversation, Message } from '../../services/aide.service';
import { CommandeService } from '../../services/commande.service';
import { PrixPipe } from '../../shared/pipes/prix.pipe';

@Component({
  selector: 'fx-chats',
  imports: [DatePipe, RouterLink, PrixPipe],
  template: `
    <div class="page">
      <div class="page-titre">
        <div><h1>Boîte de chats</h1></div>
        <div class="chat-onglets">
          <button [class.actif]="!historique()" (click)="historique.set(false)">À traiter</button>
          <button [class.actif]="historique()" (click)="historique.set(true)">Historique</button>
        </div>
      </div>
      <div class="chat-boite">
        <aside>
          @for (c of liste(); track c.id) {
            <button class="chat-case" [class.actif]="choisie()?.id === c.id" (click)="ouvrir(c.id)">
              <span class="chat-avatar">{{ c.commandeId ? '📦' : '💡' }}</span>
              <span class="chat-titre">
                <strong>Client n° {{ c.clientId }}</strong>
                <small>{{ c.commandeId ? 'Commande n° ' + c.commandeId + ' · ' + c.motif : 'Information générale' }}</small>
                <small>{{ c.dateCreation | date: 'dd/MM HH:mm' }}</small>
              </span>
              <em [class.vert]="c.ouverte">{{ c.ouverte ? 'Ouverte' : aDecider(c) ? 'À décider' : 'Fermée' }}</em>
            </button>
          } @empty {
            <p class="chat-vide">Aucune conversation</p>
          }
        </aside>

        @if (choisie(); as c) {
          <section class="chat-fenetre">
            <header>
              <div class="chat-avatar">👤</div>
              <div class="chat-titre">
                <strong>Client n° {{ c.clientId }}</strong>
                @if (c.commandeId) {
                  <small><a [routerLink]="['/commandes', c.commandeId]">Commande n° {{ c.commandeId }}</a> · {{ total(c) | prix }}</small>
                } @else {
                  <small>Information générale</small>
                }
              </div>
              @if (c.ouverte) {
                <button class="chat-btn discret" (click)="fermer(c.id)">Fermer</button>
              }
            </header>
            <div class="chat-messages">
              @for (m of messages().slice().reverse(); track m.id) {
                <div class="chat-bulle" [class.moi]="m.auteur === 'ADMIN'">{{ m.texte }}<time>{{ m.date | date: 'HH:mm' }}</time></div>
              }
            </div>
            @if (c.ouverte) {
              <footer>
                <input #texte maxlength="1000" placeholder="Votre réponse…" (keyup.enter)="envoyer(c.id, texte)" />
                <button class="chat-btn" (click)="envoyer(c.id, texte)">Envoyer ➤</button>
              </footer>
            } @else if (aDecider(c)) {
              <footer class="chat-compensation">
                <strong>Appliquer une compensation ? (maximum {{ total(c) | prix }})</strong>
                <input #montant type="number" min="0.5" step="0.5" [max]="total(c)" placeholder="Montant en DT" (input)="saisie.set(+montant.value)" />
                <button class="chat-btn" [disabled]="!(saisie() > 0 && saisie() <= total(c))" (click)="compenser(c.id, saisie())">Appliquer</button>
                <button class="chat-btn discret" (click)="compenser(c.id, 0)">Pas de compensation</button>
              </footer>
            }
          </section>
        } @else {
          <section class="chat-fenetre chat-vide">💬 Choisissez une conversation</section>
        }
      </div>
    </div>
  `,
})
export class ChatsPage {
  private readonly aide = inject(AideService);
  private readonly conversations = signal<Conversation[]>([]);
  private readonly montants = signal(new Map<number, number>());
  private readonly choix = signal<number | null>(null);
  protected readonly historique = signal(false);
  protected readonly saisie = signal(0);
  protected readonly messages = signal<Message[]>([]);
  protected readonly liste = computed(() =>
    this.conversations().filter((c) => (c.ouverte || this.aDecider(c)) !== this.historique()),
  );
  protected readonly choisie = computed(() => this.conversations().find((c) => c.id === this.choix()) ?? null);

  constructor() {
    inject(CommandeService).lister().subscribe((l) => this.montants.set(new Map(l.map((c) => [c.id, c.montantTotal]))));
    this.actualiser();
    const minuteur = setInterval(() => this.actualiser(), 3000);
    inject(DestroyRef).onDestroy(() => clearInterval(minuteur));
  }

  protected aDecider(c: Conversation): boolean {
    return !c.ouverte && !!c.commandeId && !c.compensationDecidee;
  }

  protected total(c: Conversation): number {
    return this.montants().get(c.commandeId!) ?? 0;
  }

  protected ouvrir(id: number): void {
    this.choix.set(id);
    this.saisie.set(0);
    this.messages.set([]);
    this.actualiser();
  }

  protected envoyer(id: number, champ: HTMLInputElement): void {
    if (!champ.value.trim()) return;
    this.aide.envoyer(id, champ.value).subscribe(() => {
      champ.value = '';
      this.actualiser();
    });
  }

  protected fermer(id: number): void {
    this.aide.fermer(id).subscribe(() => this.actualiser());
  }

  protected compenser(id: number, montant: number): void {
    this.aide.compenser(id, montant).subscribe(() => this.actualiser());
  }

  private actualiser(): void {
    this.aide.conversations().subscribe((c) => this.conversations.set(c));
    const id = this.choix();
    if (id) this.aide.messages(id).subscribe((m) => this.messages.set(m));
  }
}
