package com.thementalist.commande.dto;

import com.thementalist.commande.entity.Commande;
import com.thementalist.commande.entity.ModePaiement;
import com.thementalist.commande.entity.StatutCommande;

import java.time.LocalDateTime;
import java.util.List;

public record CommandeResponse(
        Long id,
        Long clientId,
        Long restaurantId,
        String adresseLivraison,
        Double montantTotal,
        ModePaiement modePaiement,
        StatutCommande statut,
        LocalDateTime dateCreation,
        LocalDateTime dateLivraison,
        List<LigneResponse> lignes
) {
    public static CommandeResponse from(Commande commande) {
        return new CommandeResponse(
                commande.getId(),
                commande.getClientId(),
                commande.getRestaurantId(),
                commande.getAdresseLivraison(),
                commande.getMontantTotal(),
                commande.getModePaiement(),
                commande.getStatut(),
                commande.getDateCreation(),
                commande.getDateLivraison(),
                commande.getLignes().stream().map(LigneResponse::from).toList()
        );
    }
}
