package tn.esprit.restaurantmicroservice.service;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tn.esprit.restaurantmicroservice.client.UtilisateurClient;
import tn.esprit.restaurantmicroservice.config.SecurityUtils;                    // NOUVEAU
import tn.esprit.restaurantmicroservice.dto.ProduitRequest;
import tn.esprit.restaurantmicroservice.dto.RestaurantRequest;
import tn.esprit.restaurantmicroservice.dto.RestaurantResponse;
import tn.esprit.restaurantmicroservice.dto.UtilisateurResponse;
import tn.esprit.restaurantmicroservice.entity.Produit;
import tn.esprit.restaurantmicroservice.entity.Restaurant;
import tn.esprit.restaurantmicroservice.enums.StatutRestaurant;                  // NOUVEAU
import tn.esprit.restaurantmicroservice.exception.ConflictException;
import tn.esprit.restaurantmicroservice.exception.ResourceNotFoundException;
import tn.esprit.restaurantmicroservice.mapper.RestaurantMapper;
import tn.esprit.restaurantmicroservice.repository.RestaurantRepository;

import java.util.List;

@Service
@Transactional
public class RestaurantService {

    private final RestaurantRepository restaurantRepository;
    private final ProduitService produitService;
    private final UtilisateurClient utilisateurClient;
    private final SecurityUtils securityUtils;                                   // NOUVEAU

    public RestaurantService(
            RestaurantRepository restaurantRepository,
            ProduitService produitService,
            UtilisateurClient utilisateurClient,
            SecurityUtils securityUtils) {                                       // CHANGÉ
        this.restaurantRepository = restaurantRepository;
        this.produitService = produitService;
        this.utilisateurClient = utilisateurClient;
        this.securityUtils = securityUtils;                                      // NOUVEAU
    }

    @Transactional(readOnly = true)
    public List<RestaurantResponse> findAll() {
        return restaurantRepository.findAll()
                .stream()
                .map(RestaurantMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public RestaurantResponse findById(Long id) {
        return RestaurantMapper.toResponse(getRestaurant(id));
    }

    // NOUVEAU : les restaurants du restaurateur connecté
    @Transactional(readOnly = true)
    public List<RestaurantResponse> findMesRestaurants(Jwt jwt) {
        UtilisateurResponse utilisateur = utilisateurClient.getUtilisateurConnecte(jwt);
        return restaurantRepository.findByPartenaireId(utilisateur.iduser())
                .stream()
                .map(RestaurantMapper::toResponse)
                .toList();
    }

    // CHANGÉ : rôle lu dans le token, statut imposé pour un restaurateur
    public RestaurantResponse create(RestaurantRequest request, Jwt jwt) {

        UtilisateurResponse utilisateur = utilisateurClient.getUtilisateurConnecte(jwt);

        boolean admin = securityUtils.isAdmin();
        Long partenaireId;

        if (admin) {
            if (request.partenaireId() == null) {
                throw new IllegalArgumentException(
                        "An administrator must specify a partenaireId");
            }
            partenaireId = request.partenaireId();
        } else {
            partenaireId = utilisateur.iduser();   // un restaurateur crée toujours pour lui-même
        }

        if (restaurantRepository.existsByEmailIgnoreCase(request.email())) {
            throw new ConflictException(
                    "A restaurant with email " + request.email() + " already exists");
        }

        Restaurant restaurant = RestaurantMapper.toEntity(request, partenaireId);

        if (!admin) {
            restaurant.setStatut(StatutRestaurant.EN_ATTENTE_VALIDATION);
        }

        return RestaurantMapper.toResponse(restaurantRepository.save(restaurant));
    }

    // CHANGÉ : seul l'admin modifie le statut et le partenaire
    public RestaurantResponse update(Long id, RestaurantRequest request, Jwt jwt) {

        Restaurant restaurant = getRestaurant(id);

        UtilisateurResponse utilisateur = utilisateurClient.getUtilisateurConnecte(jwt);

        verifierProprietaireOuAdmin(restaurant, utilisateur);

        boolean admin = securityUtils.isAdmin();

        if (restaurantRepository.existsByEmailIgnoreCaseAndIdNot(request.email(), id)) {
            throw new ConflictException(
                    "A restaurant with email " + request.email() + " already exists");
        }

        restaurant.setNom(request.nom());
        restaurant.setEmail(request.email());
        restaurant.setAdresse(request.adresse());
        restaurant.setTelephone(request.telephone());
        restaurant.setDescription(request.description());

        if (admin && request.statut() != null) {
            restaurant.setStatut(request.statut());
        }

        if (admin && request.partenaireId() != null) {
            restaurant.setPartenaireId(request.partenaireId());
        }

        return RestaurantMapper.toResponse(restaurantRepository.saveAndFlush(restaurant));
    }

    public void delete(Long id, Jwt jwt) {

        Restaurant restaurant = getRestaurant(id);

        UtilisateurResponse utilisateur = utilisateurClient.getUtilisateurConnecte(jwt);

        verifierProprietaireOuAdmin(restaurant, utilisateur);

        restaurantRepository.delete(restaurant);
    }

    public RestaurantResponse addProduitToRestaurant(
            Long restaurantId, ProduitRequest request, Jwt jwt) {

        Restaurant restaurant = getRestaurant(restaurantId);

        UtilisateurResponse utilisateur = utilisateurClient.getUtilisateurConnecte(jwt);

        verifierProprietaireOuAdmin(restaurant, utilisateur);

        ProduitRequest boundRequest = new ProduitRequest(
                request.nom(),
                request.quantite(),
                request.description(),
                request.prix(),
                request.disponibilite(),
                restaurantId
        );

        produitService.create(boundRequest, jwt);

        return RestaurantMapper.toResponse(
                restaurantRepository.findById(restaurantId).orElseThrow());
    }

    public RestaurantResponse removeProduitFromRestaurant(
            Long restaurantId, Long produitId, Jwt jwt) {

        Restaurant restaurant = getRestaurant(restaurantId);

        UtilisateurResponse utilisateur = utilisateurClient.getUtilisateurConnecte(jwt);

        verifierProprietaireOuAdmin(restaurant, utilisateur);

        Produit produit = produitService.getProduit(produitId);

        if (!restaurantId.equals(
                produit.getRestaurant() != null
                        ? produit.getRestaurant().getId()
                        : null)) {
            throw new ConflictException(
                    "Produit " + produitId + " does not belong to restaurant " + restaurantId);
        }

        restaurant.removeProduit(produit);

        return RestaurantMapper.toResponse(restaurantRepository.saveAndFlush(restaurant));
    }

    // CHANGÉ : le rôle ADMIN vient du token ; le RESTAURATEUR est déjà garanti par SecurityConfig
    private void verifierProprietaireOuAdmin(
            Restaurant restaurant, UtilisateurResponse utilisateur) {

        if (securityUtils.isAdmin()) {
            return;
        }

        if (!restaurant.getPartenaireId().equals(utilisateur.iduser())) {
            throw new AccessDeniedException(
                    "You are not authorized to manage this restaurant");
        }
    }

    private Restaurant getRestaurant(Long id) {
        return restaurantRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant", id));
    }
}