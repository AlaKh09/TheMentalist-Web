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
        return ur.findByKeycloakId(jwt.getSubject()).orElseGet(() -> {
            User u = new User();
            u.setKeycloakId(jwt.getSubject());
            u.setEmail(jwt.getClaimAsString("email"));
            u.setPrenom(jwt.getClaimAsString("given_name"));
            u.setNom(jwt.getClaimAsString("family_name"));
            u.setRole(role.CLIENT);
            u.setStatut(Statut.ACTIF);          // la ligne qui manquait
            u.setDateInscription(LocalDateTime.now());
            return ur.save(u);
        });
    }

}
