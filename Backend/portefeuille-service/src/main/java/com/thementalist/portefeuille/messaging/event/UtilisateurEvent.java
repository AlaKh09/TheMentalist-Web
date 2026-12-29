package com.thementalist.portefeuille.messaging.event;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Reçu du service Utilisateur (routing key utilisateur.valide). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record UtilisateurEvent(
        Long utilisateurId,
        String role,
        String nom,
        Long livreurId
) {
}
