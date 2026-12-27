package com.thementalist.portefeuille.dto;

import com.thementalist.portefeuille.entity.Portefeuille;

import java.time.LocalDateTime;

public record PortefeuilleResponse(
        Long id,
        Long livreurId,
        Double solde,
        LocalDateTime dateCreation,
        long nombreTransactions,
        Double especes,
        boolean bloque
) {
    public static PortefeuilleResponse from(Portefeuille portefeuille, long nombreTransactions) {
        return new PortefeuilleResponse(
                portefeuille.getId(),
                portefeuille.getLivreurId(),
                portefeuille.getSolde(),
                portefeuille.getDateCreation(),
                nombreTransactions,
                portefeuille.getEspeces() == null ? 0.0 : portefeuille.getEspeces(),
                Boolean.TRUE.equals(portefeuille.getBloque())
        );
    }
}
