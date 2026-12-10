package tn.zynix.gateway09.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;

@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    @Bean
    public SecurityWebFilterChain securityFilterChain(ServerHttpSecurity http) {
        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .authorizeExchange(ex -> ex
                        .anyExchange().permitAll()
                )
                .build();
    }

    /*
    // Restore when ready to re-enable Keycloak JWT authentication:
    @Bean
    public SecurityWebFilterChain securityFilterChain(ServerHttpSecurity http) {
        http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .authorizeExchange(ex -> ex
                        .pathMatchers(org.springframework.http.HttpMethod.OPTIONS).permitAll()
                        .pathMatchers("/swagger-ui.html", "/swagger-ui/**", "/webjars/**",
                                "/v3/api-docs", "/v3/api-docs/**",
                                "/paiement-service/v3/api-docs",
                                "/paiement-service/v3/api-docs/**",
                                "/actuator/health", "/actuator/info").permitAll()
                        .pathMatchers(org.springframework.http.HttpMethod.DELETE, "/api/paiements/**").hasRole("ADMIN")
                        .pathMatchers("/api/paiements/**").hasAnyRole("ADMIN", "CLIENT")
                        .anyExchange().authenticated()
                )
                .oauth2ResourceServer(oauth -> oauth
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(keycloakRolesConverter()))
                );
        return http.build();
    }

    private org.springframework.core.convert.converter.Converter<
            org.springframework.security.oauth2.jwt.Jwt,
            reactor.core.publisher.Mono<org.springframework.security.authentication.AbstractAuthenticationToken>> keycloakRolesConverter() {
        org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter converter =
                new org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            java.util.Map<String, Object> realmAccess = jwt.getClaim("realm_access");
            if (realmAccess == null || realmAccess.get("roles") == null) {
                return java.util.List.<org.springframework.security.core.GrantedAuthority>of();
            }
            @SuppressWarnings("unchecked")
            java.util.Collection<String> roles = (java.util.Collection<String>) realmAccess.get("roles");
            return roles.stream()
                    .<org.springframework.security.core.GrantedAuthority>map(
                            r -> new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_" + r))
                    .toList();
        });
        return new org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverterAdapter(converter);
    }
    */

}