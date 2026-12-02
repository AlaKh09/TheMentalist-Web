package com.thementalist.commande.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "${restaurant.service.name:restaurant-microservice}")
public interface RestaurantClient {
    @GetMapping("${restaurant.service.produits-path:/produits}/{id}")
    ProduitDto trouverProduit(@PathVariable("id") Long id);
}
