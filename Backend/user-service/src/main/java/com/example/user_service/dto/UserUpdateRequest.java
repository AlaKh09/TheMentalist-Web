// UserUpdateRequest.java : ce qu'un utilisateur a le droit de modifier sur LUI-MÊME
package com.example.user_service.dto;

import lombok.Getter;
import lombok.Setter;

@Getter @Setter
public class UserUpdateRequest {
    private String nom;
    private String prenom;
    private String telephone;
}