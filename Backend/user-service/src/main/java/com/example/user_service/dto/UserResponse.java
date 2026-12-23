// UserResponse.java : ce que l'API renvoie (jamais d'entité brute)
package com.example.user_service.dto;

import com.example.user_service.entities.User;

import java.time.LocalDateTime;

/** roleDemande / statutDemande / dateDemande : null s'il n'y a pas de demande de compte */
public record UserResponse(Long iduser, String nom, String prenom, String email,
                           String telephone, String role, String statut,
                           String roleDemande, String statutDemande, LocalDateTime dateDemande) {
    public static UserResponse from(User u) {
        return new UserResponse(
                u.getIduser(), u.getNom(), u.getPrenom(), u.getEmail(), u.getTelephone(),
                u.getRole() != null ? u.getRole().name() : null,
                u.getStatut() != null ? u.getStatut().name() : null,
                u.getRoleDemande() != null ? u.getRoleDemande().name() : null,
                u.getStatutDemande() != null ? u.getStatutDemande().name() : null,
                u.getDateDemande());
    }
}
