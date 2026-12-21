package tn.esprit.restaurantmicroservice.dto;

import java.time.Instant;

public record LivraisonResponse(
        Long id,
        Long commandeId,
        String statut,
        Instant dateAffectation,
        Instant dateLivraison,
        LivreurSummary livreur
) {
    public record LivreurSummary(
            Long id,
            String typeVehicule,
            Boolean disponible,
            Double latitude,
            Double longitude
    ) {}
}