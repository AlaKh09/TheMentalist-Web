package com.example.user_service.controllers;

import com.example.user_service.dto.AdminUserRequest;
import com.example.user_service.dto.DemandeRoleRequest;
import com.example.user_service.dto.UserResponse;
import com.example.user_service.dto.UserUpdateRequest;
import com.example.user_service.entities.Statut;
import com.example.user_service.entities.User;
import com.example.user_service.entities.role;
import com.example.user_service.services.DemandeCompteService;
import com.example.user_service.services.iUser;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/User")
@RequiredArgsConstructor
public class UserController {

    private final iUser iUser;
    private final DemandeCompteService demandeCompteService;

    private boolean isAdmin(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }

    // Consulter son propre profil
    @PreAuthorize("isAuthenticated()")
    /** Nom seul, pour le restaurateur et l'admin. */
    @GetMapping("/nom/{id}")
    public java.util.Map<String, String> nomClient(
            @PathVariable("id") Long id, @AuthenticationPrincipal Jwt jwt) {
        java.util.Map<?, ?> realm = jwt.getClaim("realm_access");
        java.util.Collection<?> roles = realm == null ? java.util.List.of() : (java.util.Collection<?>) realm.get("roles");
        if (!roles.contains("RESTAURATEUR") && !roles.contains("ADMIN")) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.FORBIDDEN);
        }
        var u = iUser.getUserById(id).orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(
                org.springframework.http.HttpStatus.NOT_FOUND));
        String nom = ((u.getPrenom() == null ? "" : u.getPrenom()) + " " + (u.getNom() == null ? "" : u.getNom())).trim();
        return java.util.Map.of("nom", nom);
    }

    @GetMapping("/me")
    public UserResponse getCurrentUser(
            @AuthenticationPrincipal Jwt jwt) {

        return UserResponse.from(iUser.getOrCreateFromJwt(jwt));
    }

    // Modifier son propre profil
    @PreAuthorize("isAuthenticated()")
    @PutMapping("/me")
    public UserResponse modifierMonProfil(
            @RequestBody UserUpdateRequest req,
            @AuthenticationPrincipal Jwt jwt) {

        User u = iUser.getOrCreateFromJwt(jwt);

        u.setNom(req.getNom());
        u.setPrenom(req.getPrenom());
        u.setTelephone(req.getTelephone());

        return UserResponse.from(iUser.updateUser(u));
    }

    // Soumettre une demande de changement de rôle
    @PreAuthorize("isAuthenticated()")
    @PostMapping("/me/demande-role")
    public ResponseEntity<UserResponse> soumettreDemandeRole(
            @RequestBody DemandeRoleRequest req,
            @AuthenticationPrincipal Jwt jwt) {

        User u = iUser.getOrCreateFromJwt(jwt);

        User demande = demandeCompteService.soumettreDemande(
                u,
                req.getRoleDemande()
        );

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(UserResponse.from(demande));
    }

    // Consulter un utilisateur par son ID
    @PreAuthorize("hasAnyRole('CLIENT', 'RESTAURATEUR', 'LIVREUR', 'ADMIN')")
    @GetMapping("/afficheruser/{id}")
    public ResponseEntity<UserResponse> afficherUserId(
            @PathVariable Long id,
            @AuthenticationPrincipal Jwt jwt,
            Authentication authentication) {

        Optional<User> user = iUser.getUserById(id);

        if (user.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        if (!isAdmin(authentication)
                && !jwt.getSubject().equals(user.get().getKeycloakId())) {

            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        return ResponseEntity.ok(UserResponse.from(user.get()));
    }

    // Afficher tous les utilisateurs
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/afficherusertout")
    public List<UserResponse> afficherUsers() {

        return iUser.getAllUsers()
                .stream()
                .map(UserResponse::from)
                .toList();
    }

    // Ajouter un utilisateur par l'administrateur
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/admin/ajouter")
    public ResponseEntity<UserResponse> ajouterUserAdmin(
            @RequestBody AdminUserRequest req) {

        User u = new User();

        u.setKeycloakId(req.getKeycloakId());
        u.setNom(req.getNom());
        u.setPrenom(req.getPrenom());
        u.setEmail(req.getEmail());
        u.setTelephone(req.getTelephone());
        u.setRole(role.valueOf(req.getRole()));
        u.setStatut(Statut.valueOf(req.getStatut()));
        u.setDateInscription(LocalDateTime.now());

        User created = iUser.addUser(u);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(UserResponse.from(created));
    }

    // Modifier un utilisateur par l'administrateur
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/admin/modifier/{id}")
    public ResponseEntity<UserResponse> modifierUserAdmin(
            @PathVariable Long id,
            @RequestBody AdminUserRequest req) {

        Optional<User> existing = iUser.getUserById(id);

        if (existing.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        User u = existing.get();

        // Récupérer l'ancien rôle
        role ancienRole = u.getRole();

        // Modifier les informations
        u.setNom(req.getNom());
        u.setPrenom(req.getPrenom());
        u.setEmail(req.getEmail());
        u.setTelephone(req.getTelephone());
        u.setRole(role.valueOf(req.getRole()));
        u.setStatut(Statut.valueOf(req.getStatut()));

        // Envoyer l'utilisateur et son ancien rôle au service
        User updated = iUser.updateUser(u, ancienRole);

        return ResponseEntity.ok(UserResponse.from(updated));
    }

    // Supprimer un utilisateur
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/supprimer/{id}")
    public ResponseEntity<Void> supprimerUser(
            @PathVariable Long id) {

        iUser.deleteUser(id);

        return ResponseEntity.noContent().build();
    }
}