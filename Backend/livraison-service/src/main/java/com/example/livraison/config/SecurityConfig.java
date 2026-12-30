
package com.example.livraison.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;

import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.SecurityFilterChain;

import java.util.Collection;
import java.util.List;
import java.util.Map;

@Configuration(proxyBeanMethods = false)
public class SecurityConfig {

    // Conversion des roles Keycloak
    @Bean
    Converter<Jwt, AbstractAuthenticationToken> jwtAuthenticationConverter() {

        return jwt -> {

            Map<String, Object> realmAccess =
                    jwt.getClaim("realm_access");

            List<String> roles = List.of();

            if (realmAccess != null &&
                    realmAccess.get("roles") instanceof Collection<?> collection) {

                roles = collection.stream()
                        .map(Object::toString)
                        .toList();
            }

            var authorities = roles.stream()
                    .map(role -> new SimpleGrantedAuthority("ROLE_" + role))
                    .toList();

            return new JwtAuthenticationToken(jwt, authorities);
        };
    }

    // Configuration des autorisations
    @Bean
    SecurityFilterChain livraisonSecurity(
            HttpSecurity http,
            Converter<Jwt, AbstractAuthenticationToken> jwtAuthenticationConverter
    ) throws Exception {

        return http
                .csrf(AbstractHttpConfigurer::disable)

                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )

                .authorizeHttpRequests(requests -> requests
                        // Seule la chaîne dédiée à Prometheus peut ouvrir cette route.
                        .requestMatchers("/actuator/prometheus", "/actuator/prometheus/**").denyAll()
                        .requestMatchers("/interne/**").permitAll()
                        .requestMatchers("/ws/suivi").permitAll()
                        .requestMatchers("/api/livraisons/commande/*/position").hasAnyRole("CLIENT", "LIVREUR")
                        .requestMatchers("/api/livraisons/commande/*/messages").hasAnyRole("CLIENT", "LIVREUR")
                        .requestMatchers("/api/livraisons/suivi/*").authenticated()
                        .requestMatchers("/api/livreurs/me/photo").hasRole("LIVREUR")

                        // Endpoints publics
                        .requestMatchers(
                                "/actuator/health",
                                "/actuator/health/**",
                                "/swagger-ui.html",
                                "/swagger-ui/**",
                                "/v3/api-docs",
                                "/v3/api-docs/**"
                        ).permitAll()

                        // Gestion des livreurs
                        // La fiche du livreur connecte
                        .requestMatchers(HttpMethod.GET, "/api/livreurs/me").hasRole("LIVREUR")
                        .requestMatchers(HttpMethod.PATCH, "/api/livreurs/me/disponibilite").hasRole("LIVREUR")
                        .requestMatchers(HttpMethod.GET, "/api/livreurs")
                        .hasRole("ADMIN")

                        .requestMatchers(HttpMethod.GET, "/api/livreurs/client/**")
                        .hasRole("ADMIN")

                        .requestMatchers(HttpMethod.GET, "/api/livreurs/**")
                        .hasAnyRole("ADMIN", "LIVREUR")

                        .requestMatchers(HttpMethod.POST, "/api/livreurs")
                        .hasRole("ADMIN")

                        .requestMatchers(HttpMethod.PUT, "/api/livreurs/**")
                        .hasRole("ADMIN")

                        .requestMatchers(HttpMethod.DELETE, "/api/livreurs/**")
                        .hasRole("ADMIN")

                        // Gestion des livraisons
                        .requestMatchers(HttpMethod.GET, "/api/livraisons")
                        .hasAnyRole("ADMIN", "LIVREUR")

                        .requestMatchers(HttpMethod.GET, "/api/livraisons/*/restaurant/*")
                        .hasAnyRole("ADMIN", "RESTAURATEUR")

                        .requestMatchers(HttpMethod.GET, "/api/livraisons/**")
                        .hasAnyRole("ADMIN", "LIVREUR")

                        .requestMatchers(HttpMethod.POST, "/api/livraisons/**")
                        .hasRole("ADMIN")

                        .requestMatchers(HttpMethod.PATCH, "/api/livraisons/**")
                        .hasAnyRole("ADMIN", "LIVREUR")

                        // Tout autre endpoint nécessite une authentification
                        .anyRequest().authenticated()
                )

                .oauth2ResourceServer(oauth -> oauth
                        .jwt(jwt -> jwt
                                .jwtAuthenticationConverter(jwtAuthenticationConverter)
                        )
                )

                .build();
    }
}
