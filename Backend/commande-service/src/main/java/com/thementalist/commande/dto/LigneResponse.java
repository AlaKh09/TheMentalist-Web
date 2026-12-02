package com.thementalist.commande.dto;

import com.thementalist.commande.entity.LigneCommande;

public record LigneResponse(
        Long id,
        Long produitId,
        String nomProduit,
        Double prixUnitaire,
        Integer quantite
) {
    public static LigneResponse from(LigneCommande ligne) {
        return new LigneResponse(
                ligne.getId(),
                ligne.getProduitId(),
                ligne.getNomProduit(),
                ligne.getPrixUnitaire(),
                ligne.getQuantite()
        );
    }
}
