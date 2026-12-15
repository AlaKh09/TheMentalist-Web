package tn.esprit.restaurantmicroservice.service;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tn.esprit.restaurantmicroservice.client.UtilisateurClient;
import tn.esprit.restaurantmicroservice.config.SecurityUtils;                    // NOUVEAU
import tn.esprit.restaurantmicroservice.dto.ProduitRequest;
import tn.esprit.restaurantmicroservice.dto.ProduitResponse;
import tn.esprit.restaurantmicroservice.dto.UtilisateurResponse;
import tn.esprit.restaurantmicroservice.entity.Produit;
import tn.esprit.restaurantmicroservice.entity.Restaurant;
import tn.esprit.restaurantmicroservice.exception.ConflictException;
import tn.esprit.restaurantmicroservice.exception.ResourceNotFoundException;
import tn.esprit.restaurantmicroservice.mapper.RestaurantMapper;
import tn.esprit.restaurantmicroservice.repository.ProduitRepository;
import tn.esprit.restaurantmicroservice.repository.RestaurantRepository;

import java.util.List;

@Service
@Transactional
public class ProduitService {

    private final ProduitRepository produitRepository;
    private final RestaurantRepository restaurantRepository;
    private final UtilisateurClient utilisateurClient;
    private final SecurityUtils securityUtils;                                   // NOUVEAU

    public ProduitService(
            ProduitRepository produitRepository,
            RestaurantRepository restaurantRepository,
            UtilisateurClient utilisateurClient,
            SecurityUtils securityUtils) {                                       // CHANGÉ
        this.produitRepository = produitRepository;
        this.restaurantRepository = restaurantRepository;
        this.utilisateurClient = utilisateurClient;
        this.securityUtils = securityUtils;                                      // NOUVEAU
    }

    @Transactional(readOnly = true)
    public List<ProduitResponse> findAll() {
        return produitRepository.findAll()
                .stream()
                .map(RestaurantMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProduitResponse findById(Long id) {
        return RestaurantMapper.toResponse(getProduit(id));
    }

    @Transactional(readOnly = true)
    public List<ProduitResponse> findByRestaurant(Long restaurantId) {
        if (!restaurantRepository.existsById(restaurantId)) {
            throw new ResourceNotFoundException("Restaurant", restaurantId);
        }

        return produitRepository.findByRestaurantId(restaurantId)
                .stream()
                .map(RestaurantMapper::toResponse)
                .toList();
    }

    public ProduitResponse create(ProduitRequest request, Jwt jwt) {

        if (request.restaurantId() == null) {
            throw new IllegalArgumentException("restaurantId is required to create a product");
        }

        Restaurant restaurant = getRestaurant(request.restaurantId());

        UtilisateurResponse utilisateur = utilisateurClient.getUtilisateurConnecte(jwt);

        verifierProprietaireOuAdmin(restaurant, utilisateur);

        if (produitRepository.existsByNomIgnoreCaseAndRestaurantId(
                request.nom(), request.restaurantId())) {
            throw new ConflictException(
                    "A product with name '" + request.nom()
                            + "' already exists in this restaurant");
        }

        Produit produit = RestaurantMapper.toEntity(request);
        restaurant.addProduit(produit);

        return RestaurantMapper.toResponse(produitRepository.save(produit));
    }

    public ProduitResponse update(Long id, ProduitRequest request, Jwt jwt) {

        Produit produit = getProduit(id);

        Restaurant ancienRestaurant = produit.getRestaurant();

        if (ancienRestaurant == null) {
            throw new ConflictException("This product is not associated with a restaurant");
        }

        UtilisateurResponse utilisateur = utilisateurClient.getUtilisateurConnecte(jwt);

        verifierProprietaireOuAdmin(ancienRestaurant, utilisateur);

        if (request.restaurantId() != null
                && !request.restaurantId().equals(ancienRestaurant.getId())) {

            if (!securityUtils.isAdmin()) {                                      // CHANGÉ
                throw new AccessDeniedException(
                        "Only an administrator can move a product to another restaurant");
            }

            Restaurant nouveauRestaurant = getRestaurant(request.restaurantId());
            produit.setRestaurant(nouveauRestaurant);
        }

        Long restId = produit.getRestaurant().getId();

        if (produitRepository.existsByNomIgnoreCaseAndRestaurantIdAndIdNot(
                request.nom(), restId, id)) {
            throw new ConflictException(
                    "A product with name '" + request.nom()
                            + "' already exists in this restaurant");
        }

        RestaurantMapper.updateEntity(produit, request);

        return RestaurantMapper.toResponse(produitRepository.save(produit));
    }

    public void delete(Long id, Jwt jwt) {

        Produit produit = getProduit(id);

        Restaurant restaurant = produit.getRestaurant();

        if (restaurant == null) {
            throw new ConflictException("This product is not associated with a restaurant");
        }

        UtilisateurResponse utilisateur = utilisateurClient.getUtilisateurConnecte(jwt);

        verifierProprietaireOuAdmin(restaurant, utilisateur);

        restaurant.removeProduit(produit);
        produitRepository.delete(produit);
    }

    // CHANGÉ : le rôle ADMIN vient du token
    private void verifierProprietaireOuAdmin(
            Restaurant restaurant, UtilisateurResponse utilisateur) {

        if (securityUtils.isAdmin()) {
            return;
        }

        if (!restaurant.getPartenaireId().equals(utilisateur.iduser())) {
            throw new AccessDeniedException("You are not authorized to manage this product");
        }
    }

    private Restaurant getRestaurant(Long id) {
        return restaurantRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant", id));
    }

    public Produit getProduit(Long id) {
        return produitRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Produit", id));
    }
}