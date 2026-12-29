package com.thementalist.commande.client;

import com.thementalist.commande.config.FeignConfig;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;

@FeignClient(name = "${restaurant.service.name:restaurant-microservice}", configuration = FeignConfig.class)
public interface RestaurantClient {
    @GetMapping("${restaurant.service.produits-path:/produits}/{id}")
    ProduitDto trouverProduit(@PathVariable("id") Long id);

    /** Restaurants du RESTAURATEUR connecté (partenaireId = iduser de /api/User/me), jeton relayé. */
    @org.springframework.web.bind.annotation.PostMapping("/interne/stock/{action}")
    void stock(@PathVariable("action") String action,
               @org.springframework.web.bind.annotation.RequestHeader("X-Cle-Interne") String cle,
               @org.springframework.web.bind.annotation.RequestBody List<java.util.Map<String, Object>> lignes);

    @GetMapping("/restaurants/{id}")
    RestaurantDto trouverRestaurant(@PathVariable("id") Long id);

    @GetMapping("/restaurants/mes-restaurants")
    List<RestaurantDto> mesRestaurants();
}
