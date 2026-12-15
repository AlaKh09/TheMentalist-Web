package tn.esprit.restaurantmicroservice.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.security.oauth2.jwt.Jwt;
import tn.esprit.restaurantmicroservice.dto.UtilisateurResponse;

@Component
public class UtilisateurClient {

    private final RestClient restClient;

    public UtilisateurClient(
            RestClient.Builder builder,
            @Value("${utilisateur.service.url}") String userServiceUrl
    ) {
        this.restClient = builder
                .baseUrl(userServiceUrl)
                .build();
    }

    public UtilisateurResponse getUtilisateurConnecte(Jwt jwt) {

        return restClient.get()
                .uri("/api/User/me")
                .header(
                        HttpHeaders.AUTHORIZATION,
                        "Bearer " + jwt.getTokenValue()
                )
                .retrieve()
                .body(UtilisateurResponse.class);
    }
}