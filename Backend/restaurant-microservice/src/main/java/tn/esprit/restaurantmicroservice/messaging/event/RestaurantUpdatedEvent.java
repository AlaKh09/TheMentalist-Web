package tn.esprit.restaurantmicroservice.messaging.event;

import java.time.Instant;

public record RestaurantUpdatedEvent(
        Long restaurantId,
        String nom,
        Boolean actif,
        Instant occurredAt
) {}