import { Pipe, PipeTransform } from '@angular/core';

const LIBELLES: Record<string, string> = {
  // Commande
  CREEE: 'Créée',
  CONFIRMEE: 'Confirmée',
  EN_LIVRAISON: 'En livraison',
  LIVREE: 'Livrée',
  ANNULEE: 'Annulée',
  // Paiement
  EN_ATTENTE: 'En attente',
  ACCEPTE: 'Accepté',
  REFUSE: 'Refusé',
  REFUSEE: 'Refusée',
  PAYE: 'Payé',
  REMBOURSE: 'Remboursé',
  EN_LIGNE_SIMULE: 'En ligne (simulé)',
  ESPECES: 'Espèces',
  // Livraison
  ASSIGNEE: 'Assignée',
  EN_COURS: 'En cours',
  MOTO: 'Moto',
  VOITURE: 'Voiture',
  VELO: 'Vélo',
  // Restaurant / produit
  OUVERT: 'Ouvert',
  FERME: 'Fermé',
  EN_ATTENTE_VALIDATION: 'En attente de validation',
  DISPONIBLE: 'Disponible',
  INDISPONIBLE: 'Indisponible',
  RUPTURE_DE_STOCK: 'Rupture de stock',
  // Utilisateur
  ACTIF: 'Actif',
  BLOQUE: 'Bloqué',
  CLIENT: 'Client',
  RESTAURATEUR: 'Restaurateur',
  LIVREUR: 'Livreur',
  ADMIN: 'Administrateur',
  // Portefeuille
  GAIN_LIVRAISON: 'Gain de livraison',
  RETRAIT: 'Retrait',
  AJUSTEMENT: 'Ajustement',
};

/** Libellé français d'une valeur d'enum du backend */
@Pipe({ name: 'libelle' })
export class LibellePipe implements PipeTransform {
  transform(valeur: string | null | undefined): string {
    if (!valeur) return '—';
    return LIBELLES[valeur] ?? valeur;
  }
}
