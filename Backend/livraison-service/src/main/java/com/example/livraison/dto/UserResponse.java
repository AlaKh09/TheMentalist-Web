package com.example.livraison.dto;

public record UserResponse(
        Long iduser,
        String nom,
        String prenom,
        String email,
        String role,
        String statut
) {
}