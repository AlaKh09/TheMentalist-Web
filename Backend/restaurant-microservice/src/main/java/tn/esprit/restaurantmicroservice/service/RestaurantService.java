package tn.esprit.restaurantmicroservice.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.restaurantmicroservice.dto.ProduitRequest;
import tn.esprit.restaurantmicroservice.dto.RestaurantRequest;
import tn.esprit.restaurantmicroservice.dto.RestaurantResponse;
import tn.esprit.restaurantmicroservice.entity.Produit;
import tn.esprit.restaurantmicroservice.entity.Restaurant;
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

    public RestaurantService(RestaurantRepository restaurantRepository, ProduitService produitService) {
        this.restaurantRepository = restaurantRepository;
        this.produitService = produitService;
    }

    @Transactional(readOnly = true)
    public List<RestaurantResponse> findAll() {
        return restaurantRepository.findAll().stream().map(RestaurantMapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public RestaurantResponse findById(Long id) {
        return RestaurantMapper.toResponse(getRestaurant(id));
    }

    public RestaurantResponse create(RestaurantRequest request) {
        if (restaurantRepository.existsByEmailIgnoreCase(request.email())) {
            throw new ConflictException("A restaurant with email " + request.email() + " already exists");
        }
        Restaurant saved = restaurantRepository.save(RestaurantMapper.toEntity(request));
        return RestaurantMapper.toResponse(saved);
    }

    public RestaurantResponse update(Long id, RestaurantRequest request) {
        Restaurant restaurant = getRestaurant(id);
        if (restaurantRepository.existsByEmailIgnoreCaseAndIdNot(request.email(), id)) {
            throw new ConflictException("A restaurant with email " + request.email() + " already exists");
        }
        restaurant.setNom(request.nom());
        restaurant.setEmail(request.email());
        restaurant.setAdresse(request.adresse());
        restaurant.setTelephone(request.telephone());
        if (request.statut() != null) {
            restaurant.setStatut(request.statut());
        }
        restaurant.setDescription(request.description());
        restaurant.setPartenaireId(request.partenaireId());

        return RestaurantMapper.toResponse(restaurantRepository.saveAndFlush(restaurant));
    }

    public void delete(Long id) {
        restaurantRepository.delete(getRestaurant(id));
    }

    public RestaurantResponse addProduitToRestaurant(Long restaurantId, ProduitRequest request) {
        Restaurant restaurant = getRestaurant(restaurantId);
        ProduitRequest boundRequest = new ProduitRequest(
                request.nom(),
                request.quantite(),
                request.description(),
                request.prix(),
                request.disponibilite(),
                restaurantId
        );
        produitService.create(boundRequest);
        return RestaurantMapper.toResponse(restaurantRepository.findById(restaurantId).orElseThrow());
    }

    public RestaurantResponse removeProduitFromRestaurant(Long restaurantId, Long produitId) {
        Restaurant restaurant = getRestaurant(restaurantId);
        Produit produit = produitService.getProduit(produitId);

        if (!restaurantId.equals(produit.getRestaurant() != null ? produit.getRestaurant().getId() : null)) {
            throw new ConflictException("Produit " + produitId + " does not belong to restaurant " + restaurantId);
        }

        restaurant.removeProduit(produit);
        return RestaurantMapper.toResponse(restaurantRepository.saveAndFlush(restaurant));
    }

    private Restaurant getRestaurant(Long id) {
        return restaurantRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant", id));
    }
}