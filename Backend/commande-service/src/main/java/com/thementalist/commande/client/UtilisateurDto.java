package com.thementalist.commande.client;

public record UtilisateurDto(
        Long id,
        String nom,
        String email,
        String role,
        String statut
) {
}
