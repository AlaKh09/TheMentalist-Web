package com.thementalist.portefeuille.messaging.event;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Reçu du service Livraison (routing key livraison.terminee). fraisLivraison peut être null. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record LivraisonEvent(
        Long livraisonId,
        Long commandeId,
        Long livreurId,
        String statut,
        Double fraisLivraison,
        Double montantEspeces,
        Long livreurUserId
) {
}
