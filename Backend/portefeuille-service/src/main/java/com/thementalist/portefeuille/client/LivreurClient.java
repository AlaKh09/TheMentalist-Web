package com.thementalist.portefeuille.client;

import com.thementalist.portefeuille.config.FeignConfig;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;

/** livraison-service (jeton relayé) : livreurId du portefeuille -> clientid (iduser du user-service). */
@FeignClient(name = "${livraison.service.name:livraison-service}", configuration = FeignConfig.class)
public interface LivreurClient {
    @GetMapping("/api/livreurs/{id}")
    LivreurDto trouverLivreur(@PathVariable("id") Long id);

    @GetMapping("/api/livreurs/me")
    LivreurDto moi();

    @GetMapping("/api/livreurs")
    List<LivreurDto> lister();
}
