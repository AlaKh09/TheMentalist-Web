package com.thementalist.commande.client;

public record ProduitDto(
        Long id,
        String nom,
        Double prix,
        Boolean disponibilite,
        String statut,
        Long restaurantId
) {
}
