package tn.esprit.restaurantmicroservice.dto;
public record UtilisateurResponse(
        Long iduser,
        String nom,
        String prenom,
        String email,
        String telephone,
        String role,
        String statut
) {}