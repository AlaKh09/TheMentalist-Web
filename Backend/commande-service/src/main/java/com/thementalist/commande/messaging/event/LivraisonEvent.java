package com.thementalist.commande.messaging.event;

/** Reçu du service Livraison (routing keys livraison.demarree / livraison.terminee). */
public record LivraisonEvent(
        Long livraisonId,
        Long commandeId,
        Long livreurId,
        String statut
) {
}
