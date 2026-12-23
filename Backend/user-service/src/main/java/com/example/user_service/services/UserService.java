package com.example.user_service.services;
import com.example.user_service.entities.Statut;
import com.example.user_service.entities.StatutDemande;
import com.example.user_service.entities.User;
import com.example.user_service.entities.role;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import com.example.user_service.repository.UserRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Collection;
import java.util.Map;

@Service
@RequiredArgsConstructor


public class UserService implements iUser {
        private final UserRepository ur;

        @Override
    public User addUser(User user) {return ur.save(user);}

        @Override
    public List<User> getAllUsers(){return ur.findAll();};

        @Override
    public Optional<User> getUserById(Long id){return ur.findById(id);};

        @Override
    public User updateUser(User user){return ur.save(user);}

    @Override
    public void deleteUser(Long id){ur.deleteById(id);}
    public Optional<User> getUserByKeycloakId(String keycloakId) {
        return ur.findByKeycloakId(keycloakId);
    }
    /**
     * Profil de l'utilisateur connecté, créé à la 1re connexion. Keycloak fait foi pour le rôle :
     * - le rôle FoodExpress du jeton (realm_access.roles, priorité ADMIN > RESTAURATEUR > LIVREUR > CLIENT)
     *   est recopié en base à chaque appel, et une éventuelle demande de compte est alors effacée ;
     * - jeton SANS rôle FoodExpress à la création : role = null et demande EN_ATTENTE avec le type
     *   choisi à l'inscription (claim type_compte), validée ou refusée ensuite par l'admin.
     */
    @Override
    public User getOrCreateFromJwt(Jwt jwt) {
        Optional<role> roleJeton = roleDuJeton(jwt);
        Optional<User> existant = ur.findByKeycloakId(jwt.getSubject());

        if (existant.isEmpty()) {
            User profil = new User();
            profil.setKeycloakId(jwt.getSubject());
            profil.setEmail(jwt.getClaimAsString("email"));
            profil.setPrenom(jwt.getClaimAsString("given_name"));
            profil.setNom(jwt.getClaimAsString("family_name"));
            profil.setStatut(Statut.ACTIF);
            profil.setDateInscription(LocalDateTime.now());
            if (roleJeton.isPresent()) {
                profil.setRole(roleJeton.get());
            } else {
                profil.setRoleDemande(roleDemande(jwt));
                profil.setStatutDemande(StatutDemande.EN_ATTENTE);
                profil.setDateDemande(LocalDateTime.now());
            }
            return ur.save(profil);
        }

        User user = existant.get();
        if (roleJeton.isPresent()
                && (user.getRole() != roleJeton.get() || user.getStatutDemande() != null)) {
            user.setRole(roleJeton.get());
            user.setRoleDemande(null);
            user.setStatutDemande(null);
            user.setDateDemande(null);
            return ur.save(user);
        }
        return user;
    }

    /** Rôle FoodExpress du jeton, le plus élevé : ADMIN > RESTAURATEUR > LIVREUR > CLIENT */
    static Optional<role> roleDuJeton(Jwt jwt) {
        Object realm = jwt.getClaim("realm_access");
        if (realm instanceof Map<?, ?> access && access.get("roles") instanceof Collection<?> roles) {
            for (role r : List.of(role.ADMIN, role.RESTAURATEUR, role.LIVREUR, role.CLIENT)) {
                if (roles.contains(r.name())) {
                    return Optional.of(r);
                }
            }
        }
        return Optional.empty();
    }

    /** Type choisi à l'inscription (claim type_compte) ; jamais ADMIN ; CLIENT si absent ou invalide */
    private static role roleDemande(Jwt jwt) {
        String type = jwt.getClaimAsString("type_compte");
        for (role r : List.of(role.CLIENT, role.RESTAURATEUR, role.LIVREUR)) {
            if (r.name().equalsIgnoreCase(type == null ? "" : type.trim())) {
                return r;
            }
        }
        return role.CLIENT;
    }
}
