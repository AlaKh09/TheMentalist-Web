package tn.esprit.restaurantmicroservice.messaging.event;

import java.math.BigDecimal;
import java.time.Instant;

@com.fasterxml.jackson.annotation.JsonIgnoreProperties(ignoreUnknown = true)
public record CommandeCreatedEvent(
        Long commandeId,
        Long restaurantId,
        Long clientId,
        BigDecimal montantTotal,
        java.util.List<Ligne> lignes
) {
    @com.fasterxml.jackson.annotation.JsonIgnoreProperties(ignoreUnknown = true)
    public record Ligne(Long produitId, Integer quantite) {}
}