package tn.esprit.restaurantmicroservice.service;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import tn.esprit.restaurantmicroservice.client.UtilisateurClient;
import tn.esprit.restaurantmicroservice.config.SecurityUtils;
import tn.esprit.restaurantmicroservice.dto.ProduitRequest;
import tn.esprit.restaurantmicroservice.dto.RestaurantRequest;
import tn.esprit.restaurantmicroservice.dto.RestaurantResponse;
import tn.esprit.restaurantmicroservice.dto.UtilisateurResponse;
import tn.esprit.restaurantmicroservice.entity.Produit;
import tn.esprit.restaurantmicroservice.entity.Restaurant;
import tn.esprit.restaurantmicroservice.enums.StatutRestaurant;
import tn.esprit.restaurantmicroservice.exception.ConflictException;
import tn.esprit.restaurantmicroservice.exception.ResourceNotFoundException;
import tn.esprit.restaurantmicroservice.mapper.RestaurantMapper;
import tn.esprit.restaurantmicroservice.messaging.event.ProduitUpdatedEvent;
import tn.esprit.restaurantmicroservice.messaging.event.RestaurantEventProducer;
import tn.esprit.restaurantmicroservice.messaging.event.RestaurantUpdatedEvent;
import tn.esprit.restaurantmicroservice.repository.RestaurantRepository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Service
@Transactional
public class RestaurantService {

    private final RestaurantRepository restaurantRepository;
    private final ProduitService produitService;
    private final UtilisateurClient utilisateurClient;
    private final SecurityUtils securityUtils;
    private final RestaurantEventProducer eventProducer;

    public RestaurantService(
            RestaurantRepository restaurantRepository,
            ProduitService produitService,
            UtilisateurClient utilisateurClient,
            SecurityUtils securityUtils,
            RestaurantEventProducer eventProducer) {
        this.restaurantRepository = restaurantRepository;
        this.produitService = produitService;
        this.utilisateurClient = utilisateurClient;
        this.securityUtils = securityUtils;
        this.eventProducer = eventProducer;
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

    @Transactional(readOnly = true)
    public List<RestaurantResponse> findMesRestaurants(Jwt jwt) {
        UtilisateurResponse utilisateur = utilisateurClient.getUtilisateurConnecte(jwt);
        return restaurantRepository.findByPartenaireId(utilisateur.iduser())
                .stream()
                .map(RestaurantMapper::toResponse)
                .toList();
    }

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
            partenaireId = utilisateur.iduser();
        }

        if (restaurantRepository.existsByEmailIgnoreCase(request.email())) {
            throw new ConflictException(
                    "A restaurant with email " + request.email() + " already exists");
        }

        Restaurant restaurant = RestaurantMapper.toEntity(request, partenaireId);

        if (!admin) {
            restaurant.setStatut(StatutRestaurant.EN_ATTENTE_VALIDATION);
        }

        Restaurant saved = restaurantRepository.save(restaurant);
        RestaurantResponse response = RestaurantMapper.toResponse(saved);

        afterCommit(() -> eventProducer.publishRestaurantUpdated(
                new RestaurantUpdatedEvent(
                        saved.getId(),
                        saved.getNom(),
                        resolveActif(saved),
                        Instant.now()
                )
        ));

        return response;
    }

    @org.springframework.beans.factory.annotation.Autowired
    private tn.esprit.restaurantmicroservice.repository.RestaurantRefusRepository refus;

    public RestaurantResponse changerOuverture(Long id, boolean ouvert, Jwt jwt) {
        Restaurant restaurant = getRestaurant(id);
        verifierProprietaireOuAdmin(restaurant, utilisateurClient.getUtilisateurConnecte(jwt));
        if (restaurant.getStatut() == StatutRestaurant.EN_ATTENTE_VALIDATION) {
            throw new tn.esprit.restaurantmicroservice.exception.ConflictException("Restaurant pas encore validé");
        }
        if (refus.existsById(id)) {
            throw new tn.esprit.restaurantmicroservice.exception.ConflictException("Restaurant refusé par l'administrateur");
        }
        restaurant.setStatut(ouvert ? StatutRestaurant.OUVERT : StatutRestaurant.FERME);
        return RestaurantMapper.toResponse(restaurantRepository.save(restaurant));
    }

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
        restaurant.setLatitude(request.latitude());
        restaurant.setLongitude(request.longitude());
        restaurant.setTelephone(request.telephone());
        restaurant.setDescription(request.description());

        if (admin && request.statut() != null) {
            if (request.statut() == StatutRestaurant.FERME
                    && restaurant.getStatut() == StatutRestaurant.EN_ATTENTE_VALIDATION) {
                refus.save(new tn.esprit.restaurantmicroservice.entity.RestaurantRefus(id));
            } else if (request.statut() == StatutRestaurant.OUVERT && refus.existsById(id)) {
                refus.deleteById(id);
            }
            restaurant.setStatut(request.statut());
        }

        if (admin && request.partenaireId() != null) {
            restaurant.setPartenaireId(request.partenaireId());
        }

        Restaurant saved = restaurantRepository.saveAndFlush(restaurant);
        RestaurantResponse response = RestaurantMapper.toResponse(saved);

        afterCommit(() -> eventProducer.publishRestaurantUpdated(
                new RestaurantUpdatedEvent(
                        saved.getId(),
                        saved.getNom(),
                        resolveActif(saved),
                        Instant.now()
                )
        ));

        return response;
    }

    public void delete(Long id, Jwt jwt) {
        Restaurant restaurant = getRestaurant(id);
        UtilisateurResponse utilisateur = utilisateurClient.getUtilisateurConnecte(jwt);
        verifierProprietaireOuAdmin(restaurant, utilisateur);

        Long restaurantId = restaurant.getId();
        String nom = restaurant.getNom();

        restaurantRepository.delete(restaurant);

        afterCommit(() -> eventProducer.publishRestaurantUpdated(
                new RestaurantUpdatedEvent(
                        restaurantId,
                        nom,
                        Boolean.FALSE,
                        Instant.now()
                )
        ));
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

        Restaurant updated = restaurantRepository.findById(restaurantId).orElseThrow();
        RestaurantResponse response = RestaurantMapper.toResponse(updated);

        Produit createdProduit = updated.getProduits() == null ? null : updated.getProduits().stream()
                .filter(p -> request.nom().equals(p.getNom()))
                .reduce((first, second) -> second)
                .orElse(null);

        Long produitId = createdProduit != null ? createdProduit.getId() : null;
        BigDecimal prix = toBigDecimal(request.prix());
        String statut = Boolean.TRUE.equals(request.disponibilite()) ? "DISPONIBLE" : "INDISPONIBLE";

        afterCommit(() -> eventProducer.publishProduitUpdated(
                new ProduitUpdatedEvent(
                        produitId,
                        restaurantId,
                        request.nom(),
                        prix,
                        statut,
                        Instant.now()
                )
        ));

        return response;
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

        Long removedProduitId = produit.getId();
        String produitNom = produit.getNom();
        BigDecimal prix = toBigDecimal(produit.getPrix());

        restaurant.removeProduit(produit);

        Restaurant saved = restaurantRepository.saveAndFlush(restaurant);
        RestaurantResponse response = RestaurantMapper.toResponse(saved);

        afterCommit(() -> eventProducer.publishProduitUpdated(
                new ProduitUpdatedEvent(
                        removedProduitId,
                        restaurantId,
                        produitNom,
                        prix,
                        "DELETED",
                        Instant.now()
                )
        ));

        return response;
    }

    private Boolean resolveActif(Restaurant restaurant) {
        return restaurant.getStatut() == StatutRestaurant.OUVERT; // adjust if your enum uses another active value
    }

    private BigDecimal toBigDecimal(Object prix) {
        if (prix == null) {
            return null;
        }
        if (prix instanceof BigDecimal bd) {
            return bd;
        }
        if (prix instanceof Number num) {
            return BigDecimal.valueOf(num.doubleValue());
        }
        return new BigDecimal(prix.toString());
    }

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

    private void afterCommit(Runnable action) {
        if (TransactionSynchronizationManager.isSynchronizationActive()
                && TransactionSynchronizationManager.isActualTransactionActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    action.run();
                }
            });
        } else {
            action.run();
        }
    }
}