package tn.zynix.paiement.Config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

import java.util.Collection;
import java.util.List;
import java.util.Map;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http)
            throws Exception {

        return http
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth

                        // Sans configuration dédiée, refuser toute lecture des métriques.
                        .requestMatchers("/actuator/prometheus", "/actuator/prometheus/**").denyAll()

                        // Swagger
                        .requestMatchers(
                                "/swagger-ui.html",
                                "/swagger-ui/**",
                                "/v3/api-docs/**"
                        ).permitAll()

                        // Payment authorization
                        .requestMatchers(HttpMethod.GET, "/api/paiements/compensations/*")
                        .hasAnyRole("ADMIN", "CLIENT")
                        .requestMatchers("/api/paiements/compensations/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/paiements/*/compensations")
                        .hasAnyRole("ADMIN", "SYSTEM")
                        .requestMatchers(HttpMethod.GET, "/api/paiements/*/compensations")
                        .hasAnyRole("ADMIN", "CLIENT", "SYSTEM")
                        .requestMatchers("/api/paiements/*/compensations").denyAll()
                        .requestMatchers(HttpMethod.POST, "/api/paiements/*/simulation").hasRole("CLIENT")
                        // Seul un admin confirme un paiement
                        .requestMatchers(HttpMethod.POST, "/api/paiements/*/confirmation", "/api/paiements/*/refus").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/paiements/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/paiements/**")
                        .hasRole("ADMIN")

                        .requestMatchers("/api/paiements/**")
                        .hasAnyRole("ADMIN", "CLIENT")

                        // Other endpoints require authentication
                        .anyRequest().authenticated()
                )
                .oauth2ResourceServer(oauth -> oauth
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(
                                keycloakRolesConverter()
                        ))
                )
                .build();
    }

    @Bean
    public JwtAuthenticationConverter keycloakRolesConverter() {

        JwtAuthenticationConverter converter =
                new JwtAuthenticationConverter();

        converter.setJwtGrantedAuthoritiesConverter(jwt -> {

            Map<String, Object> realmAccess =
                    jwt.getClaim("realm_access");

            if (realmAccess == null || realmAccess.get("roles") == null) {
                return List.<GrantedAuthority>of();
            }

            @SuppressWarnings("unchecked")
            Collection<String> roles =
                    (Collection<String>) realmAccess.get("roles");

            return roles.stream()
                    .map(role -> (GrantedAuthority)
                            new SimpleGrantedAuthority("ROLE_" + role))
                    .toList();
        });

        return converter;
    }
}
