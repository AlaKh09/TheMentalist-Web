/** user-service : UserResponse */
export type Role = 'CLIENT' | 'RESTAURATEUR' | 'LIVREUR' | 'ADMIN';
export type StatutUtilisateur = 'ACTIF' | 'BLOQUE';
/** Demande de compte (inscription sans rôle) : null s'il n'y en a pas */
export type StatutDemande = 'EN_ATTENTE' | 'REFUSEE';

export interface UserResponse {
  iduser: number;
  nom: string | null;
  prenom: string | null;
  email: string | null;
  telephone: string | null;
  role: Role | null;
  statut: StatutUtilisateur | null;
  /** Type choisi à l'inscription, en attente de validation par l'admin */
  roleDemande?: Role | null;
  statutDemande?: StatutDemande | null;
  dateDemande?: string | null;
}

/** POST /api/User/admin/demandes/{id}/valider */
export interface ValidationDemandeResponse {
  utilisateur: UserResponse;
  /** Fiche créée dans livraison-service (LIVREUR) */
  livreurId: number | null;
  /** Ex. fiche livreur non créée ; null si tout s'est bien passé */
  avertissement: string | null;
}

/** PUT /api/User/me : UserUpdateRequest */
export interface UserUpdateRequest {
  nom: string;
  prenom: string;
  telephone: string;
}

/** PUT /api/User/admin/modifier/{id} : AdminUserRequest */
export interface AdminUserRequest {
  keycloakId?: string | null;
  nom: string | null;
  prenom: string | null;
  email: string | null;
  telephone: string | null;
  role: Role;
  statut: StatutUtilisateur;
}

/** Entité Adresse (Lombok : Rue -> rue, Ville -> ville, LienMaps -> lienMaps) */
export interface Adresse {
  idadr?: number;
  rue: string;
  ville: string;
  lienMaps?: string | null;
  user?: { iduser: number } | null;
}
