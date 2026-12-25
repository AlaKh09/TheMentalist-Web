
package com.example.user_service.controllers;

import com.example.user_service.dto.UserResponse;
import com.example.user_service.dto.ValidationDemandeResponse;
import com.example.user_service.services.DemandeCompteService;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/User/admin/demandes")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class DemandeCompteController {

    private final DemandeCompteService demandes;

    @GetMapping
    @Operation(summary = "Demandes de compte en attente (plus anciennes d'abord)")
    public List<UserResponse> enAttente() {
        return demandes.enAttente()
                .stream()
                .map(UserResponse::from)
                .toList();
    }

    @PostMapping("/{id}/valider")
    @Operation(summary = "Valider : attribue le rôle demandé dans Keycloak et crée la fiche livreur si nécessaire")
    public ValidationDemandeResponse valider(
            @PathVariable Long id,
            @AuthenticationPrincipal Jwt jwt) {

        return demandes.valider(id, jwt.getTokenValue());
    }

    @PostMapping("/{id}/refuser")
    @Operation(summary = "Refuser : compte BLOQUE, demande REFUSEE")
    public UserResponse refuser(@PathVariable Long id) {
        return UserResponse.from(demandes.refuser(id));
    }

    @PostMapping("/{id}/synchroniser-livreur")
    @Operation(summary = "Vérifier ou créer la fiche d'un utilisateur ayant déjà le rôle LIVREUR")
    public Long synchroniserLivreur(
            @PathVariable Long id,
            @AuthenticationPrincipal Jwt jwt) {

        return demandes.synchroniserLivreur(
                id,
                jwt.getTokenValue()
        );
    }
}
