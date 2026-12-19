package com.example.user_service;

import com.example.user_service.entities.User;
import com.example.user_service.entities.role;
import com.example.user_service.repository.UserRepository;
import com.example.user_service.services.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UserRoleSyncTests {
    private final UserRepository users = mock(UserRepository.class);
    private final UserService service = new UserService(users);

    private Jwt token(String... roles) {
        return Jwt.withTokenValue("test").header("alg", "RS256").subject("subject")
                .claim("realm_access", Map.of("roles", List.of(roles))).build();
    }

    @Test
    void createsProfileWithKeycloakRole() {
        when(users.save(any(User.class))).thenAnswer(call -> call.getArgument(0));
        for (role expected : List.of(role.ADMIN, role.CLIENT)) {
            User user = service.getOrCreateFromJwt(token("offline_access", expected.name()));
            assertEquals(expected, user.getRole());
            assertEquals("subject", user.getKeycloakId());
        }
    }

    @Test
    void updatesOnlyTheRoleWhenGrantedOrRevoked() {
        User profile = new User();
        profile.setIduser(17L);
        profile.setRole(role.CLIENT);
        profile.setNom("Test");
        when(users.findByKeycloakId("subject")).thenReturn(Optional.of(profile));
        when(users.save(profile)).thenReturn(profile);
        assertEquals(role.ADMIN, service.getOrCreateFromJwt(token("CLIENT", "ADMIN")).getRole());
        assertEquals(role.ADMIN, service.getOrCreateFromJwt(token("ADMIN")).getRole());
        assertEquals(role.CLIENT, service.getOrCreateFromJwt(token("CLIENT")).getRole());
        assertEquals(17L, profile.getIduser());
        assertEquals("Test", profile.getNom());
        verify(users, times(2)).save(profile);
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
