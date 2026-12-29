package com.thementalist.commande.client;

/** Restaurant renvoyé par restaurant-microservice (seuls les champs utiles). */
public record RestaurantDto(
        Long id,
        Long partenaireId,
        Double latitude,
        Double longitude
) {
}
