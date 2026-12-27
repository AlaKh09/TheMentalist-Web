package tn.esprit.restaurantmicroservice.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {

        http
                .csrf(AbstractHttpConfigurer::disable)

                // NOUVEAU : pas de session côté serveur, le token suffit
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

                .authorizeHttpRequests(auth -> auth

                        .requestMatchers(
                                "/swagger-ui.html",
                                "/swagger-ui/**",
                                "/v3/api-docs/**"
                        ).permitAll()

                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()

                        // NOUVEAU : doit rester AVANT la règle publique (la première qui correspond gagne)
                        .requestMatchers(HttpMethod.GET, "/restaurants/mes-restaurants")
                        .hasRole("RESTAURATEUR")

                        // Donnees privees : doit rester AVANT la regle publique
                        .requestMatchers(HttpMethod.GET, "/restaurants/*/commandes/**", "/restaurants/*/livraisons/**")
                        .hasAnyRole("RESTAURATEUR", "ADMIN")
                        .requestMatchers(HttpMethod.GET,
                                "/restaurants/**",
                                "/produits/**"
                        ).permitAll()

                        .requestMatchers(HttpMethod.POST,
                                "/restaurants/**",
                                "/produits/**"
                        ).hasAnyRole("RESTAURATEUR", "ADMIN")

                        .requestMatchers(HttpMethod.PUT,
                                "/restaurants/**",
                                "/produits/**"
                        ).hasAnyRole("RESTAURATEUR", "ADMIN")

                        .requestMatchers(HttpMethod.DELETE,
                                "/restaurants/**",
                                "/produits/**"
                        ).hasAnyRole("RESTAURATEUR", "ADMIN")

                        .requestMatchers("/interne/stock/**").permitAll()
                        .anyRequest().authenticated()
                )

                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt
                                .jwtAuthenticationConverter(jwtAuthenticationConverter())
                        )
                );

        return http.build();
    }

    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(keycloakRolesConverter());
        return converter;
    }

    private Converter<Jwt, Collection<GrantedAuthority>> keycloakRolesConverter() {

        return jwt -> {
            List<GrantedAuthority> authorities = new ArrayList<>();

            Map<String, Object> realmAccess = jwt.getClaim("realm_access");

            if (realmAccess != null) {
                Object rolesObject = realmAccess.get("roles");

                if (rolesObject instanceof Collection<?> roles) {
                    for (Object role : roles) {
                        authorities.add(new SimpleGrantedAuthority("ROLE_" + role.toString()));
                    }
                }
            }
            return authorities;
        };
    }
}