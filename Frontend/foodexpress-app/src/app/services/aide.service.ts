import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { silencieux } from '../core/interceptors/http-context';

export interface Conversation { id: number; clientId: number; commandeId: number | null; motif: string | null; ouverte: boolean; compensationDecidee: boolean; dateCreation: string }
export interface Message { id: number; auteur: 'CLIENT' | 'ADMIN'; texte: string; date: string }
export interface Compensation { id: number; conversationId: number; clientId: number; commandeId: number; montant: number; date: string }

@Injectable({ providedIn: 'root' })
export class AideService {
  private readonly http = inject(HttpClient);
  private readonly base = '/api/commandes/aide';

  solde = () => this.http.get<{ solde: number }>(`${this.base}/solde`, silencieux());
  reduction = (id: number) => this.http.get<{ montant: number }>(`/api/commandes/reductions/${id}`, silencieux());
  maConversation = () => this.http.get<Conversation | null>(`${this.base}/conversation`);
  creer = (commandeId: number | null, motif: string | null, message: string) =>
    this.http.post<Conversation>(`${this.base}/conversation`, { commandeId, motif, message });
  conversations = () => this.http.get<Conversation[]>(`${this.base}/conversations`, silencieux());
  messages = (id: number) => this.http.get<Message[]>(`${this.base}/conversations/${id}/messages`, silencieux());
  envoyer = (id: number, message: string) => this.http.post<void>(`${this.base}/conversations/${id}/messages`, { message });
  fermer = (id: number) => this.http.post<void>(`${this.base}/conversations/${id}/fermer`, {});
  compenser = (id: number, montant: number) =>
    this.http.post<void>(`${this.base}/conversations/${id}/compensation?montant=${montant}`, {});
  compensations = () => this.http.get<Compensation[]>(`${this.base}/compensations`, silencieux());
}
