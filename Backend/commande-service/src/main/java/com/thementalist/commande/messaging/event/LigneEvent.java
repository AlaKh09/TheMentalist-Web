package com.thementalist.commande.messaging.event;

public record LigneEvent(
        Long produitId,
        String nomProduit,
        Integer quantite,
        Double prixUnitaire
) {
}
