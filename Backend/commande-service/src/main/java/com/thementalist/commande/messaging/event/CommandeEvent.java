package com.thementalist.commande.messaging.event;

import java.time.LocalDateTime;
import java.util.List;

/** Publié par Commande : type = CommandeCreee, CommandeConfirmee ou CommandeAnnulee. */
public record CommandeEvent(
        String type,
        Long commandeId,
        Long clientId,
        Long restaurantId,
        Double montantTotal,
        String modePaiement,
        String statut,
        String motif,
        List<LigneEvent> lignes,
        LocalDateTime date
) {
}
