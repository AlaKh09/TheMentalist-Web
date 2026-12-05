package com.thementalist.livraison.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI livraisonOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("FoodExpress - Livraison API")
                        .description("CRUD des livraisons et livreurs")
                        .version("1.0"))
                .servers(List.of(
                        new Server().url("http://localhost:8096").description("API Gateway")
                ));
    }
}