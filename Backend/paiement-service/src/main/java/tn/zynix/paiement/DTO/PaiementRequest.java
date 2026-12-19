package tn.zynix.paiement.DTO;

import tn.zynix.paiement.Model.ModePaiement;


public record PaiementRequest(
        Long commandeId,
        Long clientId,
        Double montant,
        ModePaiement type
) {}