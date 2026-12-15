package com.example.user_service.controllers;

import com.example.user_service.dto.AdminUserRequest;
import com.example.user_service.dto.UserResponse;
import com.example.user_service.dto.UserUpdateRequest;
import com.example.user_service.entities.Statut;
import com.example.user_service.entities.User;
import com.example.user_service.entities.role;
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

    // ---------- Méthode utilitaire ----------
    private boolean isAdmin(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }

    // ================= ENDPOINTS UTILISATEUR CONNECTÉ =================

    // Mon profil. Le crée automatiquement à la première connexion.
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/me")
    public UserResponse getCurrentUser(@AuthenticationPrincipal Jwt jwt) {
        return UserResponse.from(iUser.getOrCreateFromJwt(jwt));
    }

    // Je modifie MON profil (nom, prénom, téléphone uniquement).
    @PreAuthorize("isAuthenticated()")
    @PutMapping("/me")
    public UserResponse modifierMonProfil(
            @RequestBody UserUpdateRequest req,
            @AuthenticationPrincipal Jwt jwt) {

        User u = iUser.getOrCreateFromJwt(jwt);   // l'utilisateur vient du TOKEN
        u.setNom(req.getNom());
        u.setPrenom(req.getPrenom());
        u.setTelephone(req.getTelephone());
        return UserResponse.from(iUser.updateUser(u));
    }

    // Consulter un profil par id : ADMIN ou propriétaire du profil.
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

    // ================= ENDPOINTS ADMIN =================

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/afficherusertout")
    public List<UserResponse> afficherUsers() {
        return iUser.getAllUsers().stream().map(UserResponse::from).toList();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/admin/ajouter")
    public ResponseEntity<UserResponse> ajouterUserAdmin(@RequestBody AdminUserRequest req) {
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
        return ResponseEntity.status(HttpStatus.CREATED).body(UserResponse.from(created));
    }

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
        u.setNom(req.getNom());
        u.setPrenom(req.getPrenom());
        u.setEmail(req.getEmail());
        u.setTelephone(req.getTelephone());
        u.setRole(role.valueOf(req.getRole()));
        u.setStatut(Statut.valueOf(req.getStatut()));

        return ResponseEntity.ok(UserResponse.from(iUser.updateUser(u)));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/supprimer/{id}")
    public ResponseEntity<Void> supprimerUser(@PathVariable Long id) {
        iUser.deleteUser(id);
        return ResponseEntity.noContent().build();
    }
}