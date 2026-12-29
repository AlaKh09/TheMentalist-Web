package tn.esprit.restaurantmicroservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import tn.esprit.restaurantmicroservice.dto.UtilisateurResponse;

@FeignClient(name = "user-service")
public interface UtilisateurClient {
    // FeignConfig transmet le jeton de la requête courante.
    @GetMapping("/api/User/me")
    UtilisateurResponse me();

    default UtilisateurResponse getUtilisateurConnecte(Jwt jwt) {
        return me();
    }
}
