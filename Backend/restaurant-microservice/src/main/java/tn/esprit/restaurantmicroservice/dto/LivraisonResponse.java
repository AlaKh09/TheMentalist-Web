package tn.esprit.restaurantmicroservice.dto;

import java.time.LocalDateTime;

public record LivraisonResponse(
        Long id,
        Long commandeId,
        String statut,
        LocalDateTime dateAffectation,
        LocalDateTime dateLivraison,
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