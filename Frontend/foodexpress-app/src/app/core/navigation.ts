import { Injectable, signal } from '@angular/core';
import { Role } from '../models';

export interface Lien {
  chemin: string;
  libelle: string;
  icone: string;
  exact?: boolean;
}

export interface Groupe {
  libelle: string;
  icone: string;
  liens: Lien[];
}

export interface Navigation {
  liens: Lien[];
  groupes: Groupe[];
}

const PUBLIC: Lien[] = [{ chemin: '/restos', libelle: 'Restaurants', icone: 'restaurant' }];

const PAR_ROLE: Record<Exclude<Role, 'ADMIN'>, Lien[]> = {
  CLIENT: [
    { chemin: '/client/commandes', libelle: 'Mes commandes', icone: 'receipt_long' },
    { chemin: '/client/profil', libelle: 'Mon profil', icone: 'person' },
  ],
  RESTAURATEUR: [
    { chemin: '/restaurateur/restaurants', libelle: 'Mes restaurants', icone: 'storefront' },
    { chemin: '/restaurateur/commandes', libelle: 'Commandes reçues', icone: 'inbox' },
    { chemin: '/restaurateur/portefeuille', libelle: 'Mon portefeuille', icone: 'account_balance_wallet' },
  ],
  LIVREUR: [
    { chemin: '/livreur/livraisons', libelle: 'Mes livraisons', icone: 'delivery_dining' },
    { chemin: '/livreur/portefeuille', libelle: 'Mon portefeuille', icone: 'account_balance_wallet' },
  ],
};

/** Menus de l'admin, regroupés pour ne pas déborder de la navbar */
export const GROUPES_ADMIN: Groupe[] = [
  {
    libelle: 'Gestion',
    icone: 'admin_panel_settings',
    liens: [
      { chemin: '/admin/utilisateurs', libelle: 'Utilisateurs', icone: 'group' },
      { chemin: '/admin/restaurants', libelle: 'Restaurants', icone: 'storefront' },
      { chemin: '/admin/produits', libelle: 'Produits', icone: 'lunch_dining' },
    ],
  },
  {
    libelle: 'Commandes',
    icone: 'receipt_long',
    liens: [
      { chemin: '/admin/commandes', libelle: 'Commandes', icone: 'receipt_long' },
      { chemin: '/admin/chats', libelle: 'Chats', icone: 'chat' },
      { chemin: '/admin/compensations', libelle: 'Compensations', icone: 'redeem' },
      { chemin: '/admin/revenus', libelle: 'Rentrées totales', icone: 'payments' },
      { chemin: '/admin/gains', libelle: 'EXPRESS FOOD GAINS', icone: 'savings' },
      { chemin: '/admin/annulations', libelle: 'Annulations', icone: 'cancel' },
      { chemin: '/admin/paiements', libelle: 'Paiements', icone: 'payments' },
      { chemin: '/admin/livraisons', libelle: 'Livraisons', icone: 'local_shipping' },
    ],
  },
  {
    libelle: 'Livreurs',
    icone: 'two_wheeler',
    liens: [
      { chemin: '/admin/livreurs', libelle: 'Livreurs', icone: 'badge' },
    ],
  },
];

export function navigationPour(roles: Role[]): Navigation {
  if (roles.includes('ADMIN')) {
    return {
      liens: [...PUBLIC, { chemin: '/admin', libelle: 'Tableau de bord', icone: 'dashboard', exact: true }],
      groupes: GROUPES_ADMIN,
    };
  }
  const vus = new Set<string>();
  const liens = [...PUBLIC, ...roles.flatMap((r) => PAR_ROLE[r as Exclude<Role, 'ADMIN'>] ?? [])].filter(
    (l) => !vus.has(l.chemin) && !!vus.add(l.chemin),
  );
  return { liens, groupes: [] };
}

/** Ouverture du menu burger (sidenav) sur petit écran */
@Injectable({ providedIn: 'root' })
export class MenuMobile {
  readonly ouvert = signal(false);
  basculer(): void {
    this.ouvert.update((v) => !v);
  }
  fermer(): void {
    this.ouvert.set(false);
  }
}
