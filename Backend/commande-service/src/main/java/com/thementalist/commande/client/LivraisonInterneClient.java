package com.thementalist.commande.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

@FeignClient(name = "livraison-service", contextId = "livraison-interne")
public interface LivraisonInterneClient {
    @PostMapping("/interne/livraisons/{id}/abandon")
    void abandonner(@PathVariable("id") Long commandeId, @RequestHeader("X-Cle-Interne") String cle);

    @GetMapping("/interne/livraisons/{id}/livreur")
    java.util.Map<String, Object> livreur(@PathVariable("id") Long commandeId, @RequestHeader("X-Cle-Interne") String cle);
}
