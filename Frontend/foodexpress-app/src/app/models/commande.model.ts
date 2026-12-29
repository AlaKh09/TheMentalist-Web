/** commande-service */
export type StatutCommande = 'CREEE' | 'CONFIRMEE' | 'EN_LIVRAISON' | 'LIVREE' | 'ANNULEE';
export type ModePaiement = 'EN_LIGNE_SIMULE' | 'ESPECES';

export const MODES_PAIEMENT: { valeur: ModePaiement; libelle: string; icone: string }[] = [
  { valeur: 'EN_LIGNE_SIMULE', libelle: 'Paiement en ligne (simulé)', icone: 'credit_card' },
  { valeur: 'ESPECES', libelle: 'Espèces à la livraison', icone: 'payments' },
];

export const STATUTS_COMMANDE: StatutCommande[] = ['CREEE', 'CONFIRMEE', 'EN_LIVRAISON', 'LIVREE', 'ANNULEE'];

/** Copie de StatutCommande.peutPasserA (backend) */
export function transitionsPossibles(statut: StatutCommande): StatutCommande[] {
  switch (statut) {
    case 'CREEE':
      return ['CONFIRMEE', 'ANNULEE'];
    case 'CONFIRMEE':
      return ['EN_LIVRAISON', 'LIVREE', 'ANNULEE'];
    case 'EN_LIVRAISON':
      return ['LIVREE'];
    default:
      return [];
  }
}

export interface LigneRequest {
  produitId: number;
  quantite: number;
}

export interface LigneResponse {
  id: number;
  produitId: number;
  nomProduit: string;
  prixUnitaire: number;
  quantite: number;
}

export interface CommandeRequest {
  /** Ignoré par le backend pour un CLIENT (remplacé par l'id du token) */
  clientId: number;
  restaurantId: number;
  adresseLivraison: string;
  latitudeLivraison: number;
  longitudeLivraison: number;
  modePaiement: ModePaiement;
  lignes: LigneRequest[];
}

export interface CommandeResponse {
  id: number;
  clientId: number;
  restaurantId: number;
  adresseLivraison: string;
  montantTotal: number;
  modePaiement: ModePaiement;
  statut: StatutCommande;
  dateCreation: string;
  dateLivraison: string | null;
  lignes: LigneResponse[];
}

export interface StatutRequest {
  statut: StatutCommande;
}

export interface AnnulationRequest {
  motif: string;
}

export interface AnnulationResponse {
  id: number;
  commandeId: number;
  motif: string;
  dateAnnulation: string;
}
