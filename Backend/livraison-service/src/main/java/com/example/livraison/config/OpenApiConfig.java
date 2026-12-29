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

import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import org.springdoc.core.customizers.OpenApiCustomizer;

import java.util.Map;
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
                        .description("Gestion des livreurs, livraisons, messages et suivi GPS. Utilisez Authorize pour vous connecter à Keycloak.")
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

    @Bean
    OpenApiCustomizer documentationLivraison() {
        return api -> {
            api.getComponents().addSchemas("ProblemDetail", new Schema<>().type("object")
                    .addProperty("type", new Schema<>().type("string"))
                    .addProperty("title", new Schema<>().type("string"))
                    .addProperty("status", new Schema<>().type("integer"))
                    .addProperty("detail", new Schema<>().type("string"))
                    .addProperty("instance", new Schema<>().type("string"))
                    .addProperty("erreurs", new Schema<>().type("object")));
            api.getPaths().forEach((path, item) -> item.readOperations().forEach(op -> {
                var responses = op.getResponses();
                responses.put("401", new ApiResponse().description("Jeton Keycloak absent ou expiré"));
                responses.put("403", new ApiResponse().description("Rôle ou accès à la ressource insuffisant"));
                if (op.getRequestBody() != null || op.getParameters() != null) {
                    responses.put("400", new ApiResponse().description("Paramètre ou contenu invalide"));
                }
                if (path.startsWith("/api/livraisons") || path.startsWith("/api/livreurs/me")
                        || "updateLivreur".equals(op.getOperationId())) {
                    responses.put("503", new ApiResponse().description("Service distant indisponible"));
                }
                responses.forEach((code, response) -> {
                    if (List.of("400", "404", "409", "503").contains(code)) {
                        response.content(new Content().addMediaType("application/problem+json", new MediaType()
                                .schema(new Schema<>().$ref("#/components/schemas/ProblemDetail"))
                                .example(Map.of("status", Integer.parseInt(code), "detail", response.getDescription()))));
                    }
                    if (code.equals("204")) response.setContent(null);
                    var content = response.getContent();
                    if (content != null && content.containsKey("*/*")) {
                        content.addMediaType("application/json", content.remove("*/*"));
                    }
                });
                if (op.getParameters() != null) op.getParameters().forEach(p -> {
                    switch (p.getName()) {
                        case "clientid" -> p.description("Identifiant du compte User").example(5);
                        case "commandeId" -> p.description("Identifiant de la commande").example(1);
                        case "livreurId" -> p.description("Livreur choisi. Sinon, affectation automatique.").example(1);
                        case "statut" -> p.description("Nouvelle disponibilité du livreur").example("DISPONIBLE");
                        case "id" -> p.description(path.endsWith("/position") ? "Identifiant de la commande"
                                : path.startsWith("/api/livreurs") ? "Identifiant du livreur" : "Identifiant de la livraison").example(1);
                    }
                });
            }));
        };
    }
}
