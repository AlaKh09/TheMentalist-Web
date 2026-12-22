/** livraison-service */
export type StatutLivraison = 'EN_ATTENTE' | 'ASSIGNEE' | 'EN_COURS' | 'LIVREE' | 'ANNULEE';
export type TypeVehicule = 'MOTO' | 'VOITURE' | 'VELO';

export interface LivreurResume {
  id: number;
  typeVehicule: TypeVehicule | null;
  disponible: boolean;
  latitude: number;
  longitude: number;
}

export interface LivraisonResponse {
  id: number;
  commandeId: number;
  statut: StatutLivraison;
  dateCreation: string | null;
  dateAffectation: string | null;
  dateLivraison: string | null;
  livreur: LivreurResume | null;
}

/** Corps de POST/PUT /api/livreurs (entité Livreur sans id) */
export interface LivreurRequest {
  clientid: number | null;
  typeVehicule: TypeVehicule;
  disponible: boolean;
  latitude: number;
  longitude: number;
}

export const TYPES_VEHICULE: TypeVehicule[] = ['MOTO', 'VOITURE', 'VELO'];

/** Entité Livreur (getter getclientid -> "clientid" : iduser du user-service) */
export interface Livreur {
  id: number;
  clientid: number | null;
  typeVehicule: TypeVehicule | null;
  disponible: boolean;
  latitude: number;
  longitude: number;
}
