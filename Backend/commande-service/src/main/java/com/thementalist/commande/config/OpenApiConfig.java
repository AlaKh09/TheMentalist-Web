package com.thementalist.commande.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI CommandOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("FoodExpress - Paiement API")
                        .description("CRUD des paiements et compensations")
                        .version("1.0"))
                // Swagger will call the Gateway, not port 8084
                .servers(List.of(new Server().url("http://localhost:8096").description("API Gateway")));
    }
}