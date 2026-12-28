import { DatePipe } from '@angular/common';
import { Component, DestroyRef, inject, signal } from '@angular/core';
import { CommandeResponse } from '../../models';
import { AideService, Conversation, Message } from '../../services/aide.service';
import { CommandeService } from '../../services/commande.service';
import { PrixPipe } from '../../shared/pipes/prix.pipe';

@Component({
  selector: 'fx-aide',
  imports: [DatePipe, PrixPipe],
  template: `
    <div class="page chat-page">
      <div class="chat-hero">
        <div><h1>Comment pouvons-nous vous aider ?</h1><p>Notre équipe vous répond en direct</p></div>
        <div class="chat-solde"><span>Mon portefeuille</span><strong>{{ solde() | prix }}</strong></div>
      </div>

      @if (conversation(); as c) {
        <section class="chat-fenetre">
          <header>
            <div class="chat-avatar">🎧</div>
            <div class="chat-titre">
              <strong>Support FoodExpress</strong>
              <small>{{ c.commandeId ? 'Commande n° ' + c.commandeId + ' · ' + c.motif : 'Information générale' }}</small>
            </div>
            <button class="chat-btn discret" (click)="fermer(c.id)">Fermer</button>
          </header>
          <div class="chat-messages">
            @for (m of messages().slice().reverse(); track m.id) {
              <div class="chat-bulle" [class.moi]="m.auteur === 'CLIENT'">{{ m.texte }}<time>{{ m.date | date: 'HH:mm' }}</time></div>
            }
          </div>
          <footer>
            <input #texte maxlength="1000" placeholder="Écrivez votre message…" (keyup.enter)="envoyer(c.id, texte)" />
            <button class="chat-btn" (click)="envoyer(c.id, texte)">Envoyer ➤</button>
          </footer>
        </section>
      } @else {
        <div class="chat-choix">
          <button [class.actif]="choix() === 'generale'" (click)="choix.set('generale')">
            <span>💡</span><strong>Information générale</strong><small>Une question sur FoodExpress</small>
          </button>
          <button [class.actif]="choix() === 'commande'" (click)="choix.set('commande')">
            <span>📦</span><strong>Problème avec une commande</strong><small>Endommagée, froide ou brûlée</small>
          </button>
        </div>
        @if (choix()) {
          <div class="chat-formulaire">
            @if (choix() === 'commande') {
              <label>Commande
                <select (change)="commandeChoisie.set(+$any($event.target).value)">
                  @for (o of livrees(); track o.id) {
                    <option [value]="o.id">Commande n° {{ o.id }} ({{ o.montantTotal | prix }})</option>
                  }
                </select>
              </label>
              <label>Motif
                <select (change)="motifChoisi.set($any($event.target).value)">
                  <option>Commande endommagée</option>
                  <option>Commande froide</option>
                  <option>Commande brûlée</option>
                </select>
              </label>
              @if (!livrees().length) {
                <p>Aucune commande livrée pour le moment.</p>
              }
            }
            <label>Votre message<textarea #premier rows="3" maxlength="1000" placeholder="Décrivez votre demande…"></textarea></label>
            <button class="chat-btn" [disabled]="choix() === 'commande' && !livrees().length" (click)="demarrer(premier.value)">Démarrer le chat</button>
          </div>
        }
      }
    </div>
  `,
})
export class AidePage {
  private readonly aide = inject(AideService);
  protected readonly conversation = signal<Conversation | null>(null);
  protected readonly messages = signal<Message[]>([]);
  protected readonly livrees = signal<CommandeResponse[]>([]);
  protected readonly choix = signal<'' | 'generale' | 'commande'>('');
  protected readonly solde = signal(0);
  protected readonly commandeChoisie = signal<number | null>(null);
  protected readonly motifChoisi = signal('Commande endommagée');

  constructor() {
    inject(CommandeService).lister().subscribe((c) => this.livrees.set(c.filter((x) => x.statut === 'LIVREE')));
    this.charger();
    const minuteur = setInterval(() => this.actualiser(), 3000);
    inject(DestroyRef).onDestroy(() => clearInterval(minuteur));
  }

  protected demarrer(message: string): void {
    if (!message.trim()) return;
    const liee = this.choix() === 'commande';
    const commandeId = this.commandeChoisie() ?? this.livrees()[0]?.id ?? null;
    this.aide.creer(liee ? commandeId : null, liee ? this.motifChoisi() : null, message).subscribe(() => this.charger());
  }

  protected envoyer(id: number, champ: HTMLInputElement): void {
    if (!champ.value.trim()) return;
    this.aide.envoyer(id, champ.value).subscribe(() => {
      champ.value = '';
      this.actualiser();
    });
  }

  protected fermer(id: number): void {
    this.aide.fermer(id).subscribe(() => this.charger());
  }

  private charger(): void {
    this.aide.solde().subscribe((s) => this.solde.set(s.solde));
    this.aide.maConversation().subscribe((c) => {
      this.conversation.set(c);
      this.choix.set('');
      this.messages.set([]);
      this.actualiser();
    });
  }

  private actualiser(): void {
    const c = this.conversation();
    if (!c) return;
    // erreur = conversation fermée par l’admin
    this.aide.messages(c.id).subscribe({ next: (m) => this.messages.set(m), error: () => this.charger() });
  }
}
