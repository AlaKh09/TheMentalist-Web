package com.thementalist.commande.client;

import com.thementalist.commande.config.FeignConfig;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "${restaurant.service.name:restaurant-microservice}", configuration = FeignConfig.class)
public interface RestaurantClient {
    @GetMapping("${restaurant.service.produits-path:/produits}/{id}")
    ProduitDto trouverProduit(@PathVariable("id") Long id);
}
