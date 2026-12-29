/** restaurant-microservice */
export type StatutRestaurant = 'OUVERT' | 'FERME' | 'EN_ATTENTE_VALIDATION';
export type StatutProduit = 'DISPONIBLE' | 'INDISPONIBLE' | 'RUPTURE_DE_STOCK';

export interface ProduitResponse {
  id: number;
  nom: string;
  quantite: number;
  description: string | null;
  prix: number;
  disponibilite: boolean;
  statut: StatutProduit | null;
  nombreVentes: number | null;
  restaurantId: number | null;
}

/**
 * Statut à afficher : le backend met disponibilite=false quand le stock est à 0
 * (statut RUPTURE_DE_STOCK), il faut donc tester la rupture avant la disponibilité.
 */
export function statutProduit(p: Pick<ProduitResponse, 'statut' | 'disponibilite'>): StatutProduit {
  if (p.statut === 'RUPTURE_DE_STOCK') return 'RUPTURE_DE_STOCK';
  return p.disponibilite ? 'DISPONIBLE' : 'INDISPONIBLE';
}

/** Commandable : disponible et pas en rupture */
export function produitCommandable(p: Pick<ProduitResponse, 'statut' | 'disponibilite'>): boolean {
  return statutProduit(p) === 'DISPONIBLE';
}

export interface ProduitRequest {
  nom: string;
  quantite: number;
  description?: string | null;
  prix: number;
  disponibilite: boolean;
  restaurantId?: number | null;
}

export interface RestaurantResponse {
  id: number;
  nom: string;
  email: string;
  adresse: string;
  latitude: number | null;
  longitude: number | null;
  telephone: string;
  statut: StatutRestaurant;
  description: string | null;
  partenaireId: number | null;
  dateCreation: string | null;
  produits: ProduitResponse[] | null;
}

export interface RestaurantRequest {
  nom: string;
  email: string;
  adresse: string;
  latitude: number | null;
  longitude: number | null;
  telephone: string;
  /** Pris en compte uniquement pour un ADMIN */
  statut?: StatutRestaurant | null;
  description?: string | null;
  /** Obligatoire pour un ADMIN à la création */
  partenaireId?: number | null;
  produits?: ProduitRequest[] | null;
}
