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

    public void setTelephone(String valeur) {
        if (valeur != null && !valeur.isBlank() && !valeur.matches("[259]\\d{7}")) {
            throw new IllegalArgumentException("Téléphone : 8 chiffres commençant par 2, 5 ou 9");
        }
        this.telephone = valeur;
    }
    private String role;     // "CLIENT", "RESTAURATEUR", "LIVREUR", "ADMIN"
    private String statut;   // une valeur de ton enum Statut
}