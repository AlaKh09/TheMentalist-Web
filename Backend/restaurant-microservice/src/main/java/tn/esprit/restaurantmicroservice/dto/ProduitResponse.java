package tn.esprit.restaurantmicroservice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import tn.esprit.restaurantmicroservice.enums.StatutProduit;

@Schema(description = "Product returned by the API")
public record ProduitResponse(

        @Schema(example = "1")
        Long id,

        @Schema(example = "Pizza Margherita")
        String nom,

        @Schema(example = "50")
        Integer quantite,

        @Schema(example = "Tomato sauce, mozzarella, basil")
        String description,

        @Schema(example = "15.500")
        Double prix,

        @Schema(example = "true")
        Boolean disponibilite,

        @Schema(example = "DISPONIBLE")
        StatutProduit statut,

        @Schema(example = "120")
        Integer nombreVentes,

        @Schema(description = "ID of the parent restaurant", example = "1", nullable = true)
        Long restaurantId
) {
}