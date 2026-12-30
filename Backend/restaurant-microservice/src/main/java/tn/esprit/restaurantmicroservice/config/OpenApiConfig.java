package tn.esprit.restaurantmicroservice.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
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
    public OpenAPI restaurantOpenApi() {

        String securitySchemeName = "keycloak";
        String oidcUrl =
                "http://localhost:8090/realms/foodexpress/protocol/openid-connect";

        OAuthFlow authorizationCode = new OAuthFlow()
                .authorizationUrl(oidcUrl + "/auth?prompt=login")
                .tokenUrl(oidcUrl + "/token")
                .scopes(new Scopes()
                        .addString("openid", "Connexion Keycloak"));

        SecurityScheme keycloak = new SecurityScheme()
                .type(SecurityScheme.Type.OAUTH2)
                .flows(new OAuthFlows()
                        .authorizationCode(authorizationCode));

        return new OpenAPI()
                .info(new Info()
                        .title("FoodExpress - Restaurant API")
                        .version("1.0.0")
                        .description("Gestion des restaurants et des produits")
                        .contact(new Contact()
                                .name("AWD Project Team")))
                .servers(List.of(
                        new Server()
                                .url("http://localhost:8096")
                                .description("API Gateway")
                ))
                .addSecurityItem(new SecurityRequirement()
                        .addList(securitySchemeName, List.of("openid")))
                .components(new Components()
                        .addSecuritySchemes(securitySchemeName, keycloak));
    }
}