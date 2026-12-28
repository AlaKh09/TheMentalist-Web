package com.example.user_service.controllers;
import org.springframework.security.access.prepost.PreAuthorize;
import com.example.user_service.entities.Adresse;
import com.example.user_service.entities.User;
import com.example.user_service.services.iAdresse;
import com.example.user_service.services.iUser;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;
@RestController
@PreAuthorize("isAuthenticated()")
@RequestMapping("/api/Adresse")
@RequiredArgsConstructor
public class AdresseController {

    //private final iUser iUser;
    private final iAdresse iAdresse;

    @org.springframework.beans.factory.annotation.Autowired
    private com.example.user_service.repository.UserRepository utilisateurs;

    @PostMapping("/ajouter")
    @org.springframework.transaction.annotation.Transactional
    public java.util.Map<String, Object> ajouterAdresse(@RequestBody Adresse adresse,
            @org.springframework.security.core.annotation.AuthenticationPrincipal org.springframework.security.oauth2.jwt.Jwt jwt) {
        adresse.setIdadr(null);
        // un utilisateur ne crée une adresse que pour lui-même
        if (!estAdmin(jwt) || adresse.getUser() == null) adresse.setUser(moi(jwt));
        return vue(iAdresse.addAdresse(adresse));
    }

    /** ADMIN : toutes les adresses ; sinon uniquement les siennes. */
    @GetMapping("/afficheradressetout")
    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public java.util.List<java.util.Map<String, Object>> afficherAdresses(
            @org.springframework.security.core.annotation.AuthenticationPrincipal org.springframework.security.oauth2.jwt.Jwt jwt) {
        boolean admin = estAdmin(jwt);
        Long id = admin ? null : moi(jwt).getIduser();
        return iAdresse.getAllAdresses().stream()
                .filter(a -> admin || (a.getUser() != null && a.getUser().getIduser().equals(id)))
                .map(this::vue)
                .toList();
    }

    @GetMapping("/afficheradresse/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Optional<Adresse> afficherAdresseId(@PathVariable Long id) {return iAdresse.getAdresseById(id);}

    @PutMapping("/modifier")
    @PreAuthorize("hasRole('ADMIN')")
    public Adresse modifierUser(@RequestBody Adresse adresse) {
        return iAdresse.updateAdresse(adresse);
    }

    @DeleteMapping("/supprimer/{id}")
    @org.springframework.transaction.annotation.Transactional
    public void supprimerAdresse(@PathVariable("id") Long id,
            @org.springframework.security.core.annotation.AuthenticationPrincipal org.springframework.security.oauth2.jwt.Jwt jwt) {
        Adresse a = iAdresse.getAdresseById(id).orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(
                org.springframework.http.HttpStatus.NOT_FOUND));
        if (!estAdmin(jwt) && !a.getUser().getIduser().equals(moi(jwt).getIduser())) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.FORBIDDEN);
        }
        iAdresse.deleteAdresse(id);
    }

    private com.example.user_service.entities.User moi(org.springframework.security.oauth2.jwt.Jwt jwt) {
        return utilisateurs.findByKeycloakId(jwt.getSubject()).orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(
                org.springframework.http.HttpStatus.NOT_FOUND, "Profil introuvable"));
    }

    private boolean estAdmin(org.springframework.security.oauth2.jwt.Jwt jwt) {
        java.util.Map<?, ?> realm = jwt.getClaim("realm_access");
        return realm != null && realm.get("roles") instanceof java.util.Collection<?> roles && roles.contains("ADMIN");
    }

    private java.util.Map<String, Object> vue(Adresse a) {
        java.util.Map<String, Object> m = new java.util.HashMap<>();
        m.put("idadr", a.getIdadr());
        m.put("rue", a.getRue());
        m.put("ville", a.getVille());
        m.put("lienMaps", a.getLienMaps());
        m.put("user", java.util.Map.of("iduser", a.getUser().getIduser()));
        return m;
    }
}
