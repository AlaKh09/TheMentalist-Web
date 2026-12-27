
package com.example.user_service.services;

import com.example.user_service.clients.KeycloakAdminClient;
import com.example.user_service.entities.User;
import com.example.user_service.entities.role;
import com.example.user_service.entities.Statut;
import com.example.user_service.entities.StatutDemande;
import com.example.user_service.repository.UserRepository;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class UserService implements iUser {

    private final UserRepository ur;
    private final KeycloakAdminClient keycloakAdminClient;

    @Override
    public User addUser(User user) {
        return ur.save(user);
    }

    @Override
    public List<User> getAllUsers() {
        return ur.findAll();
    }

    @Override
    public Optional<User> getUserById(Long id) {
        return ur.findById(id);
    }

    @Override
    public User updateUser(User user) {
        return ur.save(user);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public User updateUser(User user, role ancienRole) {

        boolean roleModifie = ancienRole != user.getRole();

        // Seuls les comptes CLIENT peuvent changer de rôle
        if (roleModifie && ancienRole != role.CLIENT) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Seuls les utilisateurs ayant le rôle CLIENT peuvent changer de rôle"
            );
        }

        if (roleModifie
                && user.getKeycloakId() != null
                && user.getRole() != null) {

            keycloakAdminClient.modifierRoleRealm(
                    user.getKeycloakId(),
                    user.getRole().name()
            );
        }
        // Un compte bloque est aussi desactive dans Keycloak
        if (user.getKeycloakId() != null) {
            keycloakAdminClient.activerCompte(
                    user.getKeycloakId(),
                    user.getStatut() != Statut.BLOQUE
            );
        }

        return ur.save(user);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteUser(Long id) {

        User user = ur.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Utilisateur introuvable"
                ));

        if (user.getKeycloakId() != null) {
            keycloakAdminClient.supprimerUtilisateur(user.getKeycloakId());
        }

        ur.delete(user);
    }

    @Override
    public Optional<User> getUserByKeycloakId(String keycloakId) {
        return ur.findByKeycloakId(keycloakId);
    }

    @Override
    public User getOrCreateFromJwt(Jwt jwt) {

        String keycloakId = jwt.getSubject();

        Optional<User> utilisateurExistant =
                ur.findByKeycloakId(keycloakId);

        if (utilisateurExistant.isPresent()) {
            return utilisateurExistant.get();
        }

        User user = new User();

        user.setKeycloakId(keycloakId);
        user.setEmail(jwt.getClaimAsString("email"));
        user.setNom(jwt.getClaimAsString("given_name"));
        user.setPrenom(jwt.getClaimAsString("family_name"));
        user.setStatut(Statut.ACTIF);
        user.setDateInscription(LocalDateTime.now());

        role roleUtilisateur = roleDuJeton(jwt);

        if (roleUtilisateur != null) {
            user.setRole(roleUtilisateur);
        } else {

            user.setRole(role.CLIENT);
            role demande = roleDemande(jwt);
            if (demande == role.CLIENT) {
                // client : rôle attribué tout de suite, sans validation
                keycloakAdminClient.modifierRoleRealm(keycloakId, role.CLIENT.name());
            } else {
                user.setRoleDemande(demande);
                user.setStatutDemande(StatutDemande.EN_ATTENTE);
                user.setDateDemande(LocalDateTime.now());
            }
        }

        return ur.save(user);
    }

    private role roleDuJeton(Jwt jwt) {

        Map<String, Object> realmAccess =
                jwt.getClaim("realm_access");

        if (realmAccess == null) return null;

        Object rolesObject = realmAccess.get("roles");

        if (!(rolesObject instanceof List<?> roles)) return null;

        if (roles.contains("ADMIN")) return role.ADMIN;
        if (roles.contains("RESTAURATEUR")) return role.RESTAURATEUR;
        if (roles.contains("LIVREUR")) return role.LIVREUR;
        if (roles.contains("CLIENT")) return role.CLIENT;

        return null;
    }

    private role roleDemande(Jwt jwt) {

        String typeCompte =
                jwt.getClaimAsString("type_compte");

        if (typeCompte == null) return role.CLIENT;

        try {

            role roleDemande =
                    role.valueOf(typeCompte.toUpperCase());

            if (roleDemande == role.CLIENT
                    || roleDemande == role.RESTAURATEUR
                    || roleDemande == role.LIVREUR) {

                return roleDemande;
            }

        } catch (IllegalArgumentException e) {
            // Valeur invalide : rôle CLIENT par défaut
        }

        return role.CLIENT;
    }
}
