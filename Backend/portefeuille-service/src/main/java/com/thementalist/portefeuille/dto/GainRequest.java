package com.thementalist.portefeuille.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record GainRequest(
        @NotNull Long livraisonId,
        @NotNull @Positive Double montant
) {
}
