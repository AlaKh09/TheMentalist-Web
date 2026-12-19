package tn.zynix.paiement.DTO;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.v3.oas.annotations.media.Schema;

@JsonIgnoreProperties(ignoreUnknown = true)
public record CompensationRequest(
        @Schema(description = "Identifiant du client beneficiaire", requiredMode = Schema.RequiredMode.REQUIRED, minimum = "1", example = "109")
        Long clientId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "25.5") double montant,
        @Schema(example = "Commande incomplete") String motif) {}
