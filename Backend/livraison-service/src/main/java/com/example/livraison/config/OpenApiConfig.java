package com.example.livraison.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.OAuthFlow;
import io.swagger.v3.oas.models.security.OAuthFlows;
import io.swagger.v3.oas.models.security.Scopes;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI livraisonOpenApi(
            @Value("${spring.security.oauth2.resourceserver.jwt.issuer-uri}") String issuerUri) {
        String securitySchemeName = "keycloak";
        String oidcUrl = issuerUri + "/protocol/openid-connect";
        OAuthFlow authorizationCode = new OAuthFlow()
                .authorizationUrl(oidcUrl + "/auth?prompt=login")
                .tokenUrl(oidcUrl + "/token")
                .scopes(new Scopes().addString("openid", "Connexion Keycloak"));

        return new OpenAPI()
                .info(new Info()
                        .title("FoodExpress - Livraison API")
                        .description("CRUD des livraisons et livreurs")
                        .version("1.0"))
                .components(new Components().addSecuritySchemes(securitySchemeName,
                        new SecurityScheme()
                                .type(SecurityScheme.Type.OAUTH2)
                                .flows(new OAuthFlows().authorizationCode(authorizationCode))))
                .addSecurityItem(new SecurityRequirement().addList(securitySchemeName, List.of("openid")))
                .servers(List.of(
                        new Server().url("http://localhost:8096").description("API Gateway")
                ));
    }
}