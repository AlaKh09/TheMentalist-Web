package tn.esprit.restaurantmicroservice.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;

public record PaiementResponse(
        String id,
        Long commandeId,
        Long clientId,
        Double montant,
        String type,
        String statut,
        LocalDateTime datePaiement,
        Object compensation // or a CompensationResponse DTO if you map it
) {}