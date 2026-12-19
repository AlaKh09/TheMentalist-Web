package tn.zynix.paiement.DTO;

import io.swagger.v3.oas.annotations.media.Schema;

public record CompensationPatch(
        @Schema(minimum = "1", example = "1") Long clientId,
        @Schema(example = "15.5") Double montant,
        @Schema(example = "Article manquant") String motif) {}
