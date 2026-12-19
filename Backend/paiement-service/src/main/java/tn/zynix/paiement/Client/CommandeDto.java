package tn.zynix.paiement.Client;

public record CommandeDto(
        Long id,
        Long clientId,
        Long restaurantId,
        Double montantTotal,
        String modePaiement,
        String statut
) {}