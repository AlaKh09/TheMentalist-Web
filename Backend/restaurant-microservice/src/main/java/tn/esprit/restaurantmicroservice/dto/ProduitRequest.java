package tn.esprit.restaurantmicroservice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Schema(description = "Data used to create or update a product")
public record ProduitRequest(

        @Schema(description = "Product name", example = "Pizza Margherita")
        @NotBlank(message = "nom is required")
        @Size(max = 100)
        String nom,

        @Schema(description = "Available quantity in stock", example = "50")
        @NotNull(message = "quantite is required")
        @Min(value = 0, message = "quantite must be greater than or equal to 0")
        Integer quantite,

        @Schema(description = "Product description", example = "Tomato sauce, mozzarella, basil")
        String description,

        @Schema(description = "Price in TND", example = "15.500")
        @NotNull(message = "prix is required")
        @Min(value = 0, message = "prix must be positive")
        Double prix,

        @Schema(description = "Product availability flag", example = "true")
        @NotNull(message = "disponibilite is required")
        Boolean disponibilite,

        @Schema(description = "Restaurant ID (optional when creating inside a restaurant context)", example = "1")
        Long restaurantId
) {
}