package com.thementalist.portefeuille.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record RetraitRequest(
        @NotNull @Positive Double montant,
        String description
) {
}
