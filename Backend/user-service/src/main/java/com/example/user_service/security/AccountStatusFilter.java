package com.example.user_service.security;
import com.example.user_service.entities.Statut;
import com.example.user_service.entities.User;
import com.example.user_service.repository.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Optional;

public class AccountStatusFilter extends OncePerRequestFilter {

    private final UserRepository userRepository;

    public AccountStatusFilter(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication instanceof JwtAuthenticationToken jwtAuth) {

            String keycloakId = jwtAuth.getToken().getSubject();

            Optional<User> userOptional =
                    userRepository.findByKeycloakId(keycloakId);

            if (userOptional.isPresent()
                    && userOptional.get().getStatut() == Statut.BLOQUE) {

                response.sendError(
                        HttpServletResponse.SC_FORBIDDEN,
                        "Compte bloqué"
                );
                return;
            }
        }

        filterChain.doFilter(request, response);
    }
}