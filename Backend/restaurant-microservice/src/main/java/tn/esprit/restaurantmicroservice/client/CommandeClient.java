package tn.esprit.restaurantmicroservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import tn.esprit.restaurantmicroservice.config.FeignConfig;
import tn.esprit.restaurantmicroservice.dto.CommandeResponse;

import java.util.List;

@FeignClient(
        name = "commande-service",
        path = "/api/commandes",
        configuration = FeignConfig.class
)
public interface CommandeClient {

    @GetMapping
    List<CommandeResponse> getAllCommandes(
            @RequestParam(name = "restaurantId", required = false) Long restaurantId
    );

    @GetMapping("/{id}")
    CommandeResponse getCommandeById(@PathVariable("id") Long id);
}