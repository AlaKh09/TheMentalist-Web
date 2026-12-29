package com.thementalist.commande.service;

import com.thementalist.commande.client.ProduitDto;
import com.thementalist.commande.client.RestaurantClient;
import com.thementalist.commande.dto.LigneRequest;
import com.thementalist.commande.entity.LigneCommande;
import com.thementalist.commande.exception.CommandeInvalideException;
import com.thementalist.commande.exception.ServiceIndisponibleException;
import feign.FeignException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Construit une ligne de commande (nom + prix du produit).
 * Utilisé à la création d'une commande et à l'ajout d'une ligne.
 */
@Component
public class ProduitVerifier {
    private final RestaurantClient restaurantClient;
    private final boolean verifierProduits;

    public ProduitVerifier(
            RestaurantClient restaurantClient,
            @Value("${foodexpress.verifier-produits:true}") boolean verifierProduits
    ) {
        this.restaurantClient = restaurantClient;
        this.verifierProduits = verifierProduits;
    }

    @Value("${foodexpress.cle-interne:fx-interne-dev}")
    private String cleInterne;

    public com.thementalist.commande.client.RestaurantDto lieuRetrait(Long id) {
        try {
            var restaurant = restaurantClient.trouverRestaurant(id);
            if (restaurant == null || restaurant.latitude() == null || restaurant.longitude() == null)
                throw new CommandeInvalideException("Le restaurant doit renseigner sa position avant la commande.");
            return restaurant;
        } catch (FeignException.NotFound e) {
            throw new CommandeInvalideException("Restaurant introuvable");
        } catch (FeignException e) {
            throw new ServiceIndisponibleException("Le service restaurant est indisponible");
        }
    }

    public void reserverStock(java.util.List<LigneCommande> lignes) {
        if (!verifierProduits) return;
        try {
            restaurantClient.stock("reserver", cleInterne, corps(lignes));
        } catch (FeignException.Conflict e) {
            throw new CommandeInvalideException("Stock insuffisant ou restaurant fermé");
        } catch (FeignException e) {
            throw new ServiceIndisponibleException("Le service restaurant est indisponible");
        }
    }

    public void libererStock(java.util.List<LigneCommande> lignes) {
        if (!verifierProduits) return;
        try {
            restaurantClient.stock("liberer", cleInterne, corps(lignes));
        } catch (FeignException e) {
            org.slf4j.LoggerFactory.getLogger(getClass()).warn("Stock non libéré : {}", e.getMessage());
        }
    }

    private java.util.List<java.util.Map<String, Object>> corps(java.util.List<LigneCommande> lignes) {
        return lignes.stream().map(l -> java.util.Map.<String, Object>of(
                "produitId", l.getProduitId(), "quantite", l.getQuantite())).toList();
    }

    public LigneCommande construireLigne(Long restaurantId, LigneRequest ligneRequest) {
        String nomProduit = "Produit " + ligneRequest.produitId();
        Double prixUnitaire = 10.0;

        if (verifierProduits) {
            ProduitDto produit;
            try {
                produit = restaurantClient.trouverProduit(ligneRequest.produitId());
            } catch (FeignException.NotFound exception) {
                throw new CommandeInvalideException("Produit introuvable: " + ligneRequest.produitId());
            } catch (FeignException exception) {
                throw new ServiceIndisponibleException("Le service restaurant est indisponible");
            }

            if (produit == null || produit.nom() == null || produit.prix() == null) {
                throw new ServiceIndisponibleException("Le service restaurant a renvoyé un produit incomplet");
            }
            if (!Boolean.TRUE.equals(produit.disponibilite())) {
                throw new CommandeInvalideException("Produit non disponible: " + ligneRequest.produitId());
            }
            if (!restaurantId.equals(produit.restaurantId())) {
                throw new CommandeInvalideException("Le produit n'appartient pas au restaurant demandé");
            }
            nomProduit = produit.nom();
            prixUnitaire = produit.prix();
        }

        return new LigneCommande(ligneRequest.produitId(), nomProduit, prixUnitaire, ligneRequest.quantite());
    }
}
