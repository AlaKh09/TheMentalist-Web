package com.thementalist.portefeuille.dto;

import com.thementalist.portefeuille.entity.Portefeuille;

import java.time.LocalDateTime;

public record PortefeuilleResponse(
        Long id,
        Long livreurId,
        Double solde,
        LocalDateTime dateCreation,
        long nombreTransactions
) {
    public static PortefeuilleResponse from(Portefeuille portefeuille, long nombreTransactions) {
        return new PortefeuilleResponse(
                portefeuille.getId(),
                portefeuille.getLivreurId(),
                portefeuille.getSolde(),
                portefeuille.getDateCreation(),
                nombreTransactions
        );
    }
}
