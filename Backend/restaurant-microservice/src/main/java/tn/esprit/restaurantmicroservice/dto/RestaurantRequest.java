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
        @NotBlank String telephone,
        StatutRestaurant statut,
        String description,
        Long partenaireId,
        @Valid List<ProduitRequest> produits
) {}