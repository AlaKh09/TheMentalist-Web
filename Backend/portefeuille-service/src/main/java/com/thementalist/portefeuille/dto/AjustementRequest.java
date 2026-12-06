package com.thementalist.portefeuille.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** Montant positif (crédit) ou négatif (débit), mais jamais 0. */
public record AjustementRequest(
        @NotNull Double montant,
        @NotBlank String motif
) {
    @AssertTrue(message = "le montant ne doit pas être nul")
    public boolean isMontantNonNul() {
        return montant == null || montant != 0.0;
    }
}
