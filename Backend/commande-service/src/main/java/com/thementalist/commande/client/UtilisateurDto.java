package com.thementalist.commande.client;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Vue simplifiée de l'entité User du service Utilisateur. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record UtilisateurDto(
        @JsonAlias({"id", "iduser"}) Long id,
        String nom,
        String prenom,
        String email,
        String telephone,
        String statut,
        String role
) {
}
