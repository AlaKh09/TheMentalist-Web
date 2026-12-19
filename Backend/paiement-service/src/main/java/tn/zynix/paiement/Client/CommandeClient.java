package tn.zynix.paiement.Client;

import org.springframework.cloud.openfeign.FeignClient;
import feign.RequestInterceptor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "commande-service", configuration = CommandeClient.BearerRelay.class)
public interface CommandeClient {

    class BearerRelay implements RequestInterceptor {
        @Override
        public void apply(feign.RequestTemplate request) {
            if (SecurityContextHolder.getContext().getAuthentication() instanceof JwtAuthenticationToken auth) {
                request.header("Authorization", "Bearer " + auth.getToken().getTokenValue());
            }
        }
    }

    @GetMapping("/api/commandes/{id}")
    CommandeDto getCommande(@PathVariable("id") Long id);
}
