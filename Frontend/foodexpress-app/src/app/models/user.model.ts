/** user-service : UserResponse */
export type Role = 'CLIENT' | 'RESTAURATEUR' | 'LIVREUR' | 'ADMIN';
export type StatutUtilisateur = 'ACTIF' | 'BLOQUE';

export interface UserResponse {
  iduser: number;
  nom: string | null;
  prenom: string | null;
  email: string | null;
  telephone: string | null;
  role: Role | null;
  statut: StatutUtilisateur | null;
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
