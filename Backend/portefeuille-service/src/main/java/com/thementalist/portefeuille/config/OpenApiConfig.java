package com.thementalist.portefeuille.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI portefeuilleOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("FoodExpress - Portefeuille API")
                        .description("Service commun : portefeuilles et gains des livreurs")
                        .version("1.0"))
                .servers(List.of(
                        new Server().url("http://localhost:8096").description("API Gateway"),
                        new Server().url("http://localhost:8086").description("Direct (portefeuille-service)")
                ));
    }
}
