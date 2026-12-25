package com.example.user_service;

import com.example.user_service.entities.User;
import com.example.user_service.entities.role;
import com.example.user_service.repository.UserRepository;
import com.example.user_service.services.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import com.example.user_service.clients.KeycloakAdminClient;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UserRoleSyncTests {
    private final UserRepository users = mock(UserRepository.class);
    private final KeycloakAdminClient keycloakAdminClient =
            mock(KeycloakAdminClient.class);

    private final UserService service =
            new UserService(users, keycloakAdminClient);

    private Jwt token(String... roles) {
        return Jwt.withTokenValue("test").header("alg", "RS256").subject("subject")
                .claim("realm_access", Map.of("roles", List.of(roles))).build();
    }

    @Test
    void createsProfileWithKeycloakRole() {

        when(users.findByKeycloakId("subject"))
                .thenReturn(Optional.empty());

        when(users.save(any(User.class)))
                .thenAnswer(call -> call.getArgument(0));

        User admin = service.getOrCreateFromJwt(
                token("offline_access", "ADMIN")
        );

        assertEquals(role.ADMIN, admin.getRole());
        assertEquals("subject", admin.getKeycloakId());

        User client = service.getOrCreateFromJwt(
                token("offline_access", "CLIENT")
        );

        assertEquals(role.CLIENT, client.getRole());
        assertEquals("subject", client.getKeycloakId());

        verify(users, times(2)).save(any(User.class));
    }

    @Test
    void updatesOnlyTheRoleWhenGrantedOrRevoked() {
        User profile = new User();
        profile.setIduser(17L);
        profile.setRole(role.CLIENT);
        profile.setNom("Test");

        when(users.findByKeycloakId("subject"))
                .thenReturn(Optional.of(profile));

        User result1 = service.getOrCreateFromJwt(token("CLIENT", "ADMIN"));
        User result2 = service.getOrCreateFromJwt(token("ADMIN"));
        User result3 = service.getOrCreateFromJwt(token("CLIENT"));

        assertEquals(role.CLIENT, result1.getRole());
        assertEquals(role.CLIENT, result2.getRole());
        assertEquals(role.CLIENT, result3.getRole());

        assertEquals(17L, profile.getIduser());
        assertEquals("Test", profile.getNom());

        verify(users, never()).save(any(User.class));
    }

    @Test
    void preservesOtherProfilesEvenWithMultipleRoles() {
        for (role existing : List.of(role.LIVREUR, role.RESTAURATEUR)) {
            User profile = new User();
            profile.setRole(existing);
            when(users.findByKeycloakId("subject")).thenReturn(Optional.of(profile));
            assertEquals(existing, service.getOrCreateFromJwt(token(existing.name(), "CLIENT")).getRole());
            assertEquals(existing, service.getOrCreateFromJwt(token(existing.name(), "ADMIN")).getRole());
        }
        verify(users, never()).save(any(User.class));
    }

    @Test
    void preservesThePreviousFallbackForNewProfilesWithoutPaymentRoles() {
        when(users.save(any(User.class))).thenAnswer(call -> call.getArgument(0));
        assertEquals(role.CLIENT, service.getOrCreateFromJwt(token("offline_access")).getRole());
    }
}
