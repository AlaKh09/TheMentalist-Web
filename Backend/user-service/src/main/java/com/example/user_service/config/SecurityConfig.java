
package com.example.user_service.config;

import com.example.user_service.repository.UserRepository;
import com.example.user_service.security.AccountStatusFilter;

import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpMethod;

import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;

import java.util.Collection;
import java.util.List;
import java.util.Map;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            AccountStatusFilter accountStatusFilter
    ) throws Exception {

        http
                .csrf(AbstractHttpConfigurer::disable)

                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/interne/**").permitAll()
                        .requestMatchers("/actuator/prometheus").denyAll()
                        .requestMatchers(
                                HttpMethod.GET,
                                "/v3/api-docs",
                                "/v3/api-docs/**",
                                "/swagger-ui.html",
                                "/swagger-ui/**"
                        ).permitAll()

                        // Endpoints publics
                        .requestMatchers(
                                "/actuator/health",
                                "/actuator/info",
                                "/api/User/ajouter"
                        ).permitAll()

                        // Toutes les autres requêtes nécessitent un JWT valide
                        .anyRequest().authenticated()
                )

                // Validation du JWT et extraction des rôles Keycloak
                .oauth2ResourceServer(oauth2 ->
                        oauth2.jwt(jwt ->
                                jwt.jwtAuthenticationConverter(keycloakRolesConverter())
                        )
                )

                // Vérification du statut du compte après authentification JWT
                .addFilterAfter(
                        accountStatusFilter,
                        BearerTokenAuthenticationFilter.class
                );

        return http.build();
    }

    @Bean
    public Converter<Jwt, AbstractAuthenticationToken> keycloakRolesConverter() {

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

    // Création du filtre avec UserRepository
    @Bean
    public AccountStatusFilter accountStatusFilter(
            UserRepository userRepository
    ) {
        return new AccountStatusFilter(userRepository);
    }

    // Désactivation de l'enregistrement automatique du filtre Servlet
    @Bean
    public FilterRegistrationBean<AccountStatusFilter>
    accountStatusFilterRegistration(AccountStatusFilter accountStatusFilter) {

        FilterRegistrationBean<AccountStatusFilter> registration =
                new FilterRegistrationBean<>(accountStatusFilter);

        registration.setEnabled(false);

        return registration;
    }
}
