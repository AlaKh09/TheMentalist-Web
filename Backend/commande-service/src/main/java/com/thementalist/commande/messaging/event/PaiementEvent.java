package com.thementalist.commande.messaging.event;

/** Reçu du service Paiement (routing keys paiement.accepte / paiement.refuse). */
public record PaiementEvent(
        String paiementId,
        Long commandeId,
        Double montant,
        String statut,
        String motif
) {
}
