package com.thementalist.portefeuille.dto;

import jakarta.validation.constraints.NotNull;

public record PortefeuilleRequest(@NotNull Long livreurId) {
}
