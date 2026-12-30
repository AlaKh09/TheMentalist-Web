package tn.esprit.restaurantmicroservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import tn.esprit.restaurantmicroservice.config.FeignConfig;
import tn.esprit.restaurantmicroservice.dto.LivraisonResponse;

import java.util.List;
@FeignClient(
        name = "livraison-service",
        path = "/api/livraisons",
        configuration = FeignConfig.class

)
public interface LivraisonClient {

    @GetMapping
    List<LivraisonResponse> getAllLivraisons();

    @GetMapping("/{id}/restaurant/{restaurantId}")
    LivraisonResponse getLivraisonById(@PathVariable("id") Long id,
                                       @PathVariable("restaurantId") Long restaurantId);

    @PostMapping("/commande/{commandeId}")
    LivraisonResponse creerLivraisonPourCommande(@PathVariable("commandeId") Long commandeId);
}