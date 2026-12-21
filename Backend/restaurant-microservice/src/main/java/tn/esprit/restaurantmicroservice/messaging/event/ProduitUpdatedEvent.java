package tn.esprit.restaurantmicroservice.messaging.event;

import java.math.BigDecimal;
import java.time.Instant;

public record ProduitUpdatedEvent(
        Long produitId,
        Long restaurantId,
        String nom,
        BigDecimal prix,
        String statut,
        Instant occurredAt
) {}