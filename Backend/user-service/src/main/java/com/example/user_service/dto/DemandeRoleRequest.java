package com.example.user_service.dto;

import com.example.user_service.entities.role;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class DemandeRoleRequest {

    private role roleDemande;
}