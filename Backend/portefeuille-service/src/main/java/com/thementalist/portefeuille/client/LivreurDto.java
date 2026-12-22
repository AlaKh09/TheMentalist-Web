package com.thementalist.portefeuille.client;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Vue simplifiée de l'entité Livreur du service Livraison (clientid = iduser du user-service). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record LivreurDto(
        Long id,
        @JsonAlias({"clientId", "utilisateurId"}) Long clientid,
        Boolean disponible
) {
}
