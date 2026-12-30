package com.thementalist.commande.config;

import java.util.Collection;
import java.util.List;
import java.util.Map;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Sécurité HTTP du service Commande (JWT Keycloak, realm foodexpress).
 * Rôles : CLIENT, RESTAURATEUR, LIVREUR, ADMIN (realm_access.roles -> ROLE_xxx).
 * Les listeners RabbitMQ ne passent pas par HTTP et ne sont pas concernés.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private static final String CLIENT = "CLIENT";
    private static final String RESTAURATEUR = "RESTAURATEUR";
    private static final String LIVREUR = "LIVREUR";
    private static final String ADMIN = "ADMIN";

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {

        return http
                .csrf(csrf -> csrf.disable())

                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/interne/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/commandes/reductions/*").authenticated()
                        .requestMatchers("/api/commandes/aide/**").hasAnyRole(CLIENT, ADMIN)
                        .requestMatchers("/actuator/prometheus").denyAll()
                        .requestMatchers(
                                "/actuator/health",
                                "/actuator/info",
                                "/swagger-ui.html",
                                "/swagger-ui/**",
                                "/v3/api-docs",
                                "/v3/api-docs/**"
                        ).permitAll()

                        // Création de commande et ajout de lignes
                        .requestMatchers(HttpMethod.POST, "/api/commandes", "/api/commandes/*/lignes")
                                .hasAnyRole(CLIENT, ADMIN)
                        // Modification / suppression de lignes
                        .requestMatchers(HttpMethod.PUT, "/api/commandes/*/lignes/**")
                                .hasAnyRole(CLIENT, ADMIN)
                        .requestMatchers(HttpMethod.DELETE, "/api/commandes/*/lignes/**")
                                .hasAnyRole(CLIENT, ADMIN)
                        // Annulation
                        .requestMatchers(HttpMethod.POST, "/api/commandes/*/annulation")
                                .hasAnyRole(ADMIN, "RESTAURATEUR", "LIVREUR")
                        .requestMatchers(HttpMethod.PUT, "/api/commandes/*/annulation")
                                .hasAnyRole(CLIENT, ADMIN)
                        // Changement de statut
                        .requestMatchers(HttpMethod.PATCH, "/api/commandes/*/statut")
                                .hasAnyRole(RESTAURATEUR, LIVREUR, ADMIN)
                        // Suppression d'une commande
                        .requestMatchers(HttpMethod.DELETE, "/api/commandes/*")
                                .denyAll()
                        // Consultation : tout utilisateur authentifié
                        .requestMatchers(HttpMethod.GET, "/api/commandes/**")
                                .hasAnyRole(CLIENT, RESTAURATEUR, LIVREUR, ADMIN)

                        .anyRequest().hasAnyRole(CLIENT, RESTAURATEUR, LIVREUR, ADMIN)
                )


                .oauth2ResourceServer(oauth -> oauth
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(keycloakRolesConverter()))
                )

                .build();
    }

    @Bean
    public Converter<Jwt, AbstractAuthenticationToken> keycloakRolesConverter() {

        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();

        converter.setJwtGrantedAuthoritiesConverter(jwt -> {

            Map<String, Object> realmAccess = jwt.getClaim("realm_access");

            if (realmAccess == null || realmAccess.get("roles") == null) {
                return List.of();
            }

            @SuppressWarnings("unchecked")
            Collection<String> roles =
                    (Collection<String>) realmAccess.get("roles");

            return roles.stream()
                    .map(role -> (GrantedAuthority) new SimpleGrantedAuthority("ROLE_" + role))
                    .toList();
        });

        return converter;
    }
}
