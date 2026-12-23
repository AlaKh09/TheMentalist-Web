
package tn.zynix.gateway09.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverterAdapter;
import org.springframework.security.web.server.SecurityWebFilterChain;

import reactor.core.publisher.Mono;

import java.util.Collection;
import java.util.List;
import java.util.Map;

@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    @Bean
    public SecurityWebFilterChain securityFilterChain(ServerHttpSecurity http) {

        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)

                .authorizeExchange(ex -> ex

                        // OPTIONS
                        .pathMatchers(HttpMethod.OPTIONS, "/**").permitAll()

                        // Swagger public
                        .pathMatchers(
                                "/swagger-ui.html",
                                "/swagger-ui/**",
                                "/webjars/**",
                                "/v3/api-docs/**",
                                "/*/v3/api-docs/**"
                        ).permitAll()

                        // Actuator public
                        .pathMatchers("/actuator/health", "/actuator/info").permitAll()

                        // ===== MS USER =====

                        // Inscription publique
                        .pathMatchers(HttpMethod.POST, "/api/User/ajouter").permitAll()

                        // Profil de l'utilisateur connecté
                        .pathMatchers(HttpMethod.GET, "/api/User/me").authenticated()

                        // Liste de tous les utilisateurs : ADMIN
                        .pathMatchers(HttpMethod.GET, "/api/User/afficherusertout")
                        .hasRole("ADMIN")

                        // Consulter un utilisateur par ID
                        .pathMatchers(HttpMethod.GET, "/api/User/afficheruser/**")
                        .hasAnyRole("CLIENT", "RESTAURATEUR", "LIVREUR", "ADMIN")

                        // Modifier son propre profil (PUT /api/User/me, @PreAuthorize isAuthenticated côté user-service)
                        // La modification par l'admin (/api/User/admin/modifier/{id}) est contrôlée par user-service (ADMIN).
                        .pathMatchers(HttpMethod.PUT, "/api/User/me").authenticated()

                        // Supprimer un utilisateur : ADMIN
                        .pathMatchers(HttpMethod.DELETE, "/api/User/supprimer/**")
                        .hasRole("ADMIN")

                        // Endpoints admin de user-service (demandes de compte, modifier, ajouter) : ADMIN
                        .pathMatchers("/api/User/admin/**")
                        .hasRole("ADMIN")

                        // ===== MS RESTAURANT =====

                        .pathMatchers(HttpMethod.GET,
                                "/restaurants/**",
                                "/produits/**"
                        ).permitAll()

                        .pathMatchers(HttpMethod.POST,
                                "/restaurants/**",
                                "/produits/**"
                        ).hasAnyRole("RESTAURATEUR", "ADMIN")

                        .pathMatchers(HttpMethod.PUT,
                                "/restaurants/**",
                                "/produits/**"
                        ).hasAnyRole("RESTAURATEUR", "ADMIN")

                        .pathMatchers(HttpMethod.DELETE,
                                "/restaurants/**",
                                "/produits/**"
                        ).hasAnyRole("RESTAURATEUR", "ADMIN")

                        // Toutes les autres routes : au moins un rôle FoodExpress. Un compte créé par
                        // inscription (sans rôle tant que l'admin ne l'a pas validé) n'a donc accès qu'à
                        // GET/PUT /api/User/me, aux lectures publiques, à actuator et au Swagger (règles ci-dessus).
                        .anyExchange().hasAnyRole("CLIENT", "RESTAURATEUR", "LIVREUR", "ADMIN")
                )

                // Validation du JWT Keycloak et extraction des rôles
                .oauth2ResourceServer(oauth -> oauth
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(keycloakRolesConverter()))
                )

                .build();
    }

    // Conversion des rôles Keycloak en autorités Spring Security
    @Bean
    public Converter<Jwt, Mono<AbstractAuthenticationToken>> keycloakRolesConverter() {

        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();

        converter.setJwtGrantedAuthoritiesConverter(jwt -> {

            Map<String, Object> realmAccess = jwt.getClaim("realm_access");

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

        return new ReactiveJwtAuthenticationConverterAdapter(converter);
    }
}
