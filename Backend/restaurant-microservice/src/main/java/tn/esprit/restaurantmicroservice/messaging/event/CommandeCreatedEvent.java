package tn.esprit.restaurantmicroservice.messaging.event;

import java.math.BigDecimal;
import java.time.Instant;

public record CommandeCreatedEvent(
        Long commandeId,
        Long restaurantId,
        Long clientId,
        BigDecimal montantTotal,
        Instant occurredAt
) {}