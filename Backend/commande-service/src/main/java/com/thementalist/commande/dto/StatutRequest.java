package com.thementalist.commande.dto;

import com.thementalist.commande.entity.StatutCommande;
import jakarta.validation.constraints.NotNull;

public record StatutRequest(@NotNull StatutCommande statut) {
}
