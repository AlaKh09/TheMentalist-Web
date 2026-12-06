package com.thementalist.portefeuille.dto;

import com.thementalist.portefeuille.entity.Transaction;
import com.thementalist.portefeuille.entity.TypeTransaction;

import java.time.LocalDateTime;

public record TransactionResponse(
        Long id,
        Long portefeuilleId,
        Long livraisonId,
        Double montant,
        TypeTransaction type,
        String description,
        LocalDateTime dateTransaction
) {
    public static TransactionResponse from(Transaction transaction) {
        return new TransactionResponse(
                transaction.getId(),
                transaction.getPortefeuille().getId(),
                transaction.getLivraisonId(),
                transaction.getMontant(),
                transaction.getType(),
                transaction.getDescription(),
                transaction.getDateTransaction()
        );
    }
}
