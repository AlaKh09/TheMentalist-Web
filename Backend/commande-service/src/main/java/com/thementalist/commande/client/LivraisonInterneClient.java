package com.thementalist.commande.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

@FeignClient(name = "livraison-interne", url = "${foodexpress.livraison.url:http://localhost:8085}")
public interface LivraisonInterneClient {
    @PostMapping("/interne/livraisons/{id}/abandon")
    void abandonner(@PathVariable("id") Long commandeId, @RequestHeader("X-Cle-Interne") String cle);

    @GetMapping("/interne/livraisons/{id}/livreur")
    java.util.Map<String, Object> livreur(@PathVariable("id") Long commandeId, @RequestHeader("X-Cle-Interne") String cle);

    @PostMapping("/interne/livraisons/{id}/auto")
    void assigner(@PathVariable("id") Long commandeId, @RequestHeader("X-Cle-Interne") String cle);
}
