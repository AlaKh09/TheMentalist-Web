package com.thementalist.commande.dto;

import com.thementalist.commande.entity.AnnulationCommande;

import java.time.LocalDateTime;

public record AnnulationResponse(
        Long id,
        Long commandeId,
        String motif,
        LocalDateTime dateAnnulation
) {
    public static AnnulationResponse from(AnnulationCommande annulation) {
        return new AnnulationResponse(
                annulation.getId(),
                annulation.getCommande().getId(),
                annulation.getMotif(),
                annulation.getDateAnnulation()
        );
    }
}
