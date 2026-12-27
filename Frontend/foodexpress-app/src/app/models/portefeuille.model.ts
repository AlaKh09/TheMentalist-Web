/** portefeuille-service (livreurId = id de l'entité Livreur) */
export type TypeTransaction = 'GAIN_LIVRAISON' | 'RETRAIT' | 'AJUSTEMENT';

export interface PortefeuilleResponse {
  id: number;
  livreurId: number;
  solde: number;
  dateCreation: string;
  nombreTransactions: number;
  especes: number;
  bloque: boolean;
}

export interface TransactionResponse {
  id: number;
  portefeuilleId: number;
  livraisonId: number | null;
  montant: number;
  type: TypeTransaction;
  description: string | null;
  dateTransaction: string;
}

export interface GainsResponse {
  livreurId: number;
  totalGains: number;
  nombreLivraisons: number;
  debut: string | null;
  fin: string | null;
}

/** POST /api/portefeuilles/{livreurId}/ajustements : montant positif (crédit) ou négatif (débit), jamais 0 */
export interface AjustementRequest {
  montant: number;
  motif: string;
}

export interface RetraitRequest {
  montant: number;
  description?: string | null;
}
