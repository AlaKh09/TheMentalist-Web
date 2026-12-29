package com.example.livraison.dto;

import com.example.livraison.entity.TypeVehicule;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

public record LivreurRequest(
        @NotNull @Positive @Schema(description = "Identifiant du compte dans User", example = "5") Long clientid,
        @NotNull @Schema(example = "MOTO") TypeVehicule typeVehicule,
        @NotNull @Schema(example = "true") Boolean disponible,
        @NotNull @DecimalMin("-90") @DecimalMax("90") @Schema(example = "36.8065") Double latitude,
        @NotNull @DecimalMin("-180") @DecimalMax("180") @Schema(example = "10.1815") Double longitude
) {}
