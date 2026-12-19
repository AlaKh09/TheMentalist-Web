package com.example.user_service.services;
import com.example.user_service.entities.Statut;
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
    @Override
    public User getOrCreateFromJwt(Jwt jwt) {
        User user = ur.findByKeycloakId(jwt.getSubject()).orElseGet(() -> {
            User profile = new User();
            profile.setKeycloakId(jwt.getSubject());
            profile.setEmail(jwt.getClaimAsString("email"));
            profile.setPrenom(jwt.getClaimAsString("given_name"));
            profile.setNom(jwt.getClaimAsString("family_name"));
            profile.setStatut(Statut.ACTIF);
            profile.setDateInscription(LocalDateTime.now());
            return profile;
        });
        role existing = user.getRole();
        if (existing != null && existing != role.CLIENT && existing != role.ADMIN) {
            return user;
        }
        role tokenRole = paymentRole(jwt).orElse(existing == null ? role.CLIENT : existing);
        if (existing == tokenRole) {
            return user;
        }
        user.setRole(tokenRole);
        return ur.save(user);
    }

    private Optional<role> paymentRole(Jwt jwt) {
        Object realm = jwt.getClaim("realm_access");
        if (realm instanceof Map<?, ?> access && access.get("roles") instanceof Collection<?> roles) {
            if (roles.contains("ADMIN")) return Optional.of(role.ADMIN);
            if (roles.contains("CLIENT")) return Optional.of(role.CLIENT);
        }
        // Preserve the previous profile behaviour for all other accounts.
        return Optional.empty();
    }
}
