package com.thementalist.commande.client;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Vue simplifiée de l'entité User du service Utilisateur (statut : ACTIF / BLOQUE). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record UtilisateurDto(
        @JsonAlias({"id", "iduser"}) Long iduser,
        String nom,
        String prenom,
        String email,
        String telephone,
        String role,
        String statut
) {
}
