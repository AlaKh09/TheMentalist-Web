package com.thementalist.commande.dto;

import com.thementalist.commande.entity.ModePaiement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record CommandeRequest(
        @NotNull Long clientId,
        @NotNull Long restaurantId,
        @NotBlank String adresseLivraison,
        @jakarta.validation.constraints.NotNull @jakarta.validation.constraints.DecimalMin("-85") @jakarta.validation.constraints.DecimalMax("85") Double latitudeLivraison,
        @jakarta.validation.constraints.NotNull @jakarta.validation.constraints.DecimalMin("-180") @jakarta.validation.constraints.DecimalMax("180") Double longitudeLivraison,
        @NotNull ModePaiement modePaiement,
        @NotEmpty List<@Valid LigneRequest> lignes
) {
}
