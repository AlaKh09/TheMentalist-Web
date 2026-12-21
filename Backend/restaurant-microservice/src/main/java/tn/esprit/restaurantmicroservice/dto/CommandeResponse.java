package tn.esprit.restaurantmicroservice.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record CommandeResponse(
        Long id,
        Long clientId,
        Long restaurantId,
        String adresseLivraison,
        String modePaiement,
        String statut,
        BigDecimal montantTotal,
        LocalDateTime dateCreation,
        LocalDateTime dateLivraison,
        List<CommandeLigneResponse> lignes
) {
    public record CommandeLigneResponse(
            Long produitId,
            String nomProduit,
            Integer quantite,
            BigDecimal prixUnitaire
    ) {}
}