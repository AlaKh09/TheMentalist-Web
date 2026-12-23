package com.example.user_service.dto;

/**
 * Résultat de POST /api/User/admin/demandes/{id}/valider.
 * livreurId : fiche créée dans livraison-service (LIVREUR seulement) ; avertissement : null si tout s'est bien passé.
 */
public record ValidationDemandeResponse(UserResponse utilisateur, Long livreurId, String avertissement) {
}
