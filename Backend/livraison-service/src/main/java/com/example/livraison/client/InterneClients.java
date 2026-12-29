package com.example.livraison.client;

import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Value;
import java.util.Map;

/** Appels internes (clé partagée) vers user-service et commande-service. */
@Component
public class InterneClients {
    @Value("${foodexpress.cle-interne:fx-interne-dev}")
    private String cle;
    private final CommandeClient commandes;
    private final UserClient utilisateurs;

    public InterneClients(CommandeClient commandes, UserClient utilisateurs) {
        this.commandes = commandes;
        this.utilisateurs = utilisateurs;
    }

    public Map<String, Object> contact(Long userId) {
        return utilisateurs.contact(userId, cle);
    }

    public record TrajetCommande(Long clientId, Double latitudeRestaurant, Double longitudeRestaurant,
                                 Double latitudeLivraison, Double longitudeLivraison) {}

    public TrajetCommande trajet(Long commandeId) {
        return commandes.trajet(commandeId, cle);
    }

    public Map<String, Object> commande(Long commandeId) {
        return commandes.commande(commandeId, cle);
    }
}
