package tn.esprit.restaurantmicroservice.dto;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import tn.esprit.restaurantmicroservice.dto.ProduitRequest;
import tn.esprit.restaurantmicroservice.enums.StatutRestaurant;

import java.util.List;

public record RestaurantRequest(
        @NotBlank @Size(max = 100) String nom,
        @NotBlank @Email String email,
        @NotBlank String adresse,
        @jakarta.validation.constraints.NotNull @jakarta.validation.constraints.DecimalMin("-85") @jakarta.validation.constraints.DecimalMax("85") Double latitude,
        @jakarta.validation.constraints.NotNull @jakarta.validation.constraints.DecimalMin("-180") @jakarta.validation.constraints.DecimalMax("180") Double longitude,
        @NotBlank @jakarta.validation.constraints.Pattern(regexp = "[259]\\d{7}", message = "8 chiffres commençant par 2, 5 ou 9")
        String telephone,
        StatutRestaurant statut,
        String description,
        Long partenaireId,
        @Valid List<ProduitRequest> produits
) {}