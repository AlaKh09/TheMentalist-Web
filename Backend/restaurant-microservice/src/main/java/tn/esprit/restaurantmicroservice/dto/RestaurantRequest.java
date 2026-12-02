package tn.esprit.restaurantmicroservice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import tn.esprit.restaurantmicroservice.enums.StatutRestaurant;

import java.util.List;

@Schema(description = "Data used to create or update a restaurant")
public record RestaurantRequest(

        @Schema(description = "Restaurant name", example = "Le Gourmet")
        @NotBlank(message = "nom is required")
        @Size(max = 100)
        String nom,

        @Schema(description = "Unique contact email", example = "contact@legourmet.tn")
        @NotBlank(message = "email is required")
        @Email(message = "email must be valid")
        String email,

        @Schema(description = "Physical address", example = "Avenue Habib Bourguiba, Tunis")
        @NotBlank(message = "adresse is required")
        String adresse,

        @Schema(description = "Phone number", example = "+21671000000")
        @NotBlank(message = "telephone is required")
        String telephone,

        @Schema(description = "Restaurant status", example = "OUVERT")
        StatutRestaurant statut,

        @Schema(description = "Restaurant description", example = "Traditional Tunisian seafood restaurant")
        String description,

        @Schema(description = "ID of the owner partner", example = "10")
        @NotNull(message = "partenaireId is required")
        Long partenaireId,

        @Schema(description = "Optional initial list of products to create along with the restaurant")
        @Valid
        List<ProduitRequest> produits
) {
}