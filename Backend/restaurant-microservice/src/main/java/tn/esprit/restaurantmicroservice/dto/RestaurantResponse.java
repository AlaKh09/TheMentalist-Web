package tn.esprit.restaurantmicroservice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import tn.esprit.restaurantmicroservice.enums.StatutRestaurant;

import java.time.LocalDateTime;
import java.util.List;

@Schema(description = "Restaurant returned by the API")
public record RestaurantResponse(

        @Schema(example = "1")
        Long id,

        @Schema(example = "Le Gourmet")
        String nom,

        @Schema(example = "contact@legourmet.tn")
        String email,

        @Schema(example = "Avenue Habib Bourguiba, Tunis")
        String adresse,
        Double latitude,
        Double longitude,

        @Schema(example = "+21671000000")
        String telephone,

        @Schema(example = "OUVERT")
        StatutRestaurant statut,

        @Schema(example = "Traditional Tunisian seafood restaurant")
        String description,

        @Schema(example = "10")
        Long partenaireId,

        @Schema(example = "2026-03-30T10:15:30")
        LocalDateTime dateCreation,

        List<ProduitResponse> produits
) {
}