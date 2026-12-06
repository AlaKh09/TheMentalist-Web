package com.thementalist.portefeuille.exception;

import java.time.LocalDateTime;

public record ErreurResponse(
        LocalDateTime date,
        int status,
        String erreur,
        String message
) {
}
