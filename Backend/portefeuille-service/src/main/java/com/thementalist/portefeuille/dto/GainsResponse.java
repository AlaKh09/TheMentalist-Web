package com.thementalist.portefeuille.dto;

import java.time.LocalDateTime;

/** debut / fin valent null si la période n'est pas limitée. */
public record GainsResponse(
        Long livreurId,
        Double totalGains,
        long nombreLivraisons,
        LocalDateTime debut,
        LocalDateTime fin
) {
}
