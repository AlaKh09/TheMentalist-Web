package com.thementalist.commande.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record LigneRequest(
        @NotNull Long produitId,
        @NotNull @Min(1) Integer quantite
) {
}
