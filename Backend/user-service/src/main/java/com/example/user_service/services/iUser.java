package com.example.user_service.services;

import com.example.user_service.entities.User;
import com.example.user_service.entities.role;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;
import java.util.Optional;

public interface iUser {

    User addUser(User user);

    List<User> getAllUsers();

    Optional<User> getUserById(Long id);

    User updateUser(User user);

    User updateUser(User user, role ancienRole);

    void deleteUser(Long id);

    Optional<User> getUserByKeycloakId(String keycloakId);

    User getOrCreateFromJwt(Jwt jwt);
}