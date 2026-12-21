package tn.esprit.restaurantmicroservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import tn.esprit.restaurantmicroservice.config.FeignConfig;
import tn.esprit.restaurantmicroservice.dto.PaiementResponse;

import java.util.List;

@FeignClient(
        name = "paiement-service",
        path = "/api/paiements",
        configuration = FeignConfig.class
)
public interface PaiementClient {

    @GetMapping
    List<PaiementResponse> getAllPaiements();

    @GetMapping("/{id}")
    PaiementResponse getPaiementById(@PathVariable("id") Long id);

    @GetMapping(params = "commandeId")
    List<PaiementResponse> findByCommande(@RequestParam("commandeId") Long commandeId);
}