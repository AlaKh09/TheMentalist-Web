package com.example.livraison.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;

@FeignClient(name = "commande-service", url = "${foodexpress.commande.url}")
public interface CommandeClient {

    @GetMapping("/api/commandes/{id}")
    java.util.Map<String, Object> getDetails(
            @PathVariable("id") Long id,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization);

    @GetMapping("/api/commandes/{id}")
    ResponseEntity<Void> getCommande(
            @PathVariable("id") Long id,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization);
}
