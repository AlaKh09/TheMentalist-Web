package tn.esprit.restaurantmicroservice.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI restaurantOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Restaurant Microservice API")
                        .version("1.0.0")
                        .description("REST API to manage restaurants and their products.")
                        .contact(new Contact().name("AWD Project Team")))
                .servers(List.of(
                        new Server().url("http://localhost:8096").description("API Gateway")
                ));
    }
}