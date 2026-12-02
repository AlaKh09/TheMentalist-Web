package com.thementalist.commande.dto;

import jakarta.validation.constraints.NotBlank;

public record AnnulationRequest(@NotBlank String motif) {
}
