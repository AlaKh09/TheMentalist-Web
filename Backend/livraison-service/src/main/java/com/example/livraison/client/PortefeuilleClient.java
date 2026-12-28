package com.example.livraison.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;

@FeignClient(name = "portefeuille-service", url = "${foodexpress.portefeuille.url:http://localhost:8086}")
public interface PortefeuilleClient {
    @GetMapping("/interne/caisses")
    java.util.List<java.util.Map<String, Object>> caisses(@RequestHeader("X-Cle-Interne") String cle);

    @GetMapping("/api/portefeuilles/{livreurId}")
    java.util.Map<String, Object> getPortefeuille(
            @PathVariable("livreurId") Long livreurId,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization);
}
