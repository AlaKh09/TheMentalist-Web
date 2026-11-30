package tn.zynix.paiement.Client;

public record CommandeDto(Long id, Long clientId, Double montantTotal, String statut) {}