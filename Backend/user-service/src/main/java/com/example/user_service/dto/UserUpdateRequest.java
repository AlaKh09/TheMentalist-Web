// UserUpdateRequest.java : ce qu'un utilisateur a le droit de modifier sur LUI-MÊME
package com.example.user_service.dto;

import lombok.Getter;
import lombok.Setter;

@Getter @Setter
public class UserUpdateRequest {
    private String nom;
    private String prenom;
    private String telephone;

    public void setTelephone(String valeur) {
        if (valeur != null && !valeur.isBlank() && !valeur.matches("[259]\\d{7}")) {
            throw new IllegalArgumentException("Téléphone : 8 chiffres commençant par 2, 5 ou 9");
        }
        this.telephone = valeur;
    }
}