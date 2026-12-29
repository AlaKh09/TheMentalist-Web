package com.example.livraison.dto;

import com.example.livraison.entity.*;
import io.swagger.v3.oas.annotations.media.Schema;

public record LivreurResponse(
        @Schema(example = "1") Long id, @Schema(example = "5") Long clientid,
        TypeVehicule typeVehicule, boolean disponible, StatutDisponibilite statutDisponibilite,
        double latitude, double longitude) {
    public static LivreurResponse from(Livreur l) {
        return new LivreurResponse(l.getId(), l.getClientid(), l.getTypeVehicule(), l.isDisponible(),
                l.getStatutDisponibilite(), l.getLatitude(), l.getLongitude());
    }
}
