// AdminUserRequest.java : utilisé uniquement par les endpoints ADMIN
package com.example.user_service.dto;

import lombok.Getter;
import lombok.Setter;

@Getter @Setter
public class AdminUserRequest {
    private String keycloakId;
    private String nom;
    private String prenom;
    private String email;
    private String telephone;
    private String role;     // "CLIENT", "RESTAURATEUR", "LIVREUR", "ADMIN"
    private String statut;   // une valeur de ton enum Statut
}