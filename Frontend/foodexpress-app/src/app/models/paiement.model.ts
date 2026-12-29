/** paiement-service */
import { ModePaiement } from './commande.model';

export type StatutPaiement = 'EN_ATTENTE' | 'ACCEPTE' | 'REFUSE' | 'PAYE' | 'REMBOURSE';

export interface PaiementRequest {
  commandeId: number;
  clientId?: number | null;
  montant?: number | null;
  type?: ModePaiement | null;
}

export interface Compensation {
  id: string | null;
  clientId: number | null;
  montant: number;
  motif: string | null;
  dateCompensation: string | null;
}

export interface Paiement {
  carteMasquee?: string | null;
  dateVerification?: string | null;
  id: string;
  commandeId: number;
  clientId: number | null;
  montant: number;
  type: ModePaiement | null;
  statut: StatutPaiement;
  datePaiement: string | null;
  compensation: Compensation | null;
}
