package com.thementalist.portefeuille.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.OAuthFlow;
import io.swagger.v3.oas.models.security.OAuthFlows;
import io.swagger.v3.oas.models.security.Scopes;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI portefeuilleOpenApi() {
        String securitySchemeName = "keycloak";
        String oidcUrl = "http://localhost:8090/realms/foodexpress/protocol/openid-connect";

        OAuthFlow authorizationCode = new OAuthFlow()
                .authorizationUrl(oidcUrl + "/auth?prompt=login")
                .tokenUrl(oidcUrl + "/token")
                .scopes(new Scopes().addString("openid", "Connexion Keycloak"));

        SecurityScheme keycloak = new SecurityScheme()
                .type(SecurityScheme.Type.OAUTH2)
                .flows(new OAuthFlows().authorizationCode(authorizationCode));

        return new OpenAPI()
                .info(new Info()
                        .title("FoodExpress - Portefeuille API")
                        .description("Service commun : portefeuilles et gains des livreurs")
                        .version("1.0"))
                .servers(List.of(
                        new Server().url("http://localhost:8096").description("API Gateway"),
                        new Server().url("http://localhost:8086").description("Direct (portefeuille-service)")
                ))
                .addSecurityItem(new SecurityRequirement()
                        .addList(securitySchemeName, List.of("openid")))
                .components(new Components()
                        .addSecuritySchemes(securitySchemeName, keycloak));
    }
}
