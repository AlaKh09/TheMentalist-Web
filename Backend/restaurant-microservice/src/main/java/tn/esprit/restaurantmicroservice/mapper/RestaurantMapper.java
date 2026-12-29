
package tn.esprit.restaurantmicroservice.mapper;

import tn.esprit.restaurantmicroservice.dto.ProduitRequest;
import tn.esprit.restaurantmicroservice.dto.ProduitResponse;
import tn.esprit.restaurantmicroservice.dto.RestaurantRequest;
import tn.esprit.restaurantmicroservice.dto.RestaurantResponse;
import tn.esprit.restaurantmicroservice.entity.Produit;
import tn.esprit.restaurantmicroservice.entity.Restaurant;

import java.util.Collections;
import java.util.List;

public final class RestaurantMapper {

    private RestaurantMapper() {
    }

    // ================= PRODUIT =================

    public static Produit toEntity(ProduitRequest request) {
        return new Produit(
                request.nom(),
                request.quantite(),
                request.description(),
                request.prix(),
                request.disponibilite()
        );
    }

    public static void updateEntity(Produit produit, ProduitRequest request) {
        produit.setNom(request.nom());
        produit.setQuantite(request.quantite());
        produit.setDescription(request.description());
        produit.setPrix(request.prix());
        produit.setDisponibilite(request.disponibilite());
    }

    public static ProduitResponse toResponse(Produit produit) {
        if (produit == null) {
            return null;
        }

        Long restaurantId = produit.getRestaurant() != null
                ? produit.getRestaurant().getId()
                : null;

        return new ProduitResponse(
                produit.getId(),
                produit.getNom(),
                produit.getQuantite(),
                produit.getDescription(),
                produit.getPrix(),
                produit.getDisponibilite(),
                produit.getStatut(),
                produit.getNombreVentes(),
                restaurantId
        );
    }

    // ================= RESTAURANT =================

    // partenaireId est fourni par le backend, pas par le frontend.
    public static Restaurant toEntity(
            RestaurantRequest request,
            Long partenaireId
    ) {
        Restaurant restaurant = new Restaurant(
                request.nom(),
                request.email(),
                request.adresse(),
                request.telephone(),
                request.statut(),
                request.description(),
                partenaireId
        );

        restaurant.setLatitude(request.latitude());
        restaurant.setLongitude(request.longitude());
        if (request.produits() != null) {
            for (ProduitRequest pReq : request.produits()) {
                restaurant.addProduit(toEntity(pReq));
            }
        }

        return restaurant;
    }

    public static RestaurantResponse toResponse(Restaurant restaurant) {
        if (restaurant == null) {
            return null;
        }

        List<ProduitResponse> produits = restaurant.getProduits() != null
                ? restaurant.getProduits()
                .stream()
                .map(RestaurantMapper::toResponse)
                .toList()
                : Collections.emptyList();

        return new RestaurantResponse(
                restaurant.getId(),
                restaurant.getNom(),
                restaurant.getEmail(),
                restaurant.getAdresse(),
                restaurant.getLatitude(),
                restaurant.getLongitude(),
                restaurant.getTelephone(),
                restaurant.getStatut(),
                restaurant.getDescription(),
                restaurant.getPartenaireId(),
                restaurant.getDateCreation(),
                produits
        );
    }
}
