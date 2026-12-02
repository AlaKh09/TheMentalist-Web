package tn.esprit.restaurantmicroservice.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.restaurantmicroservice.dto.ProduitRequest;
import tn.esprit.restaurantmicroservice.dto.ProduitResponse;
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

    public ProduitService(ProduitRepository produitRepository, RestaurantRepository restaurantRepository) {
        this.produitRepository = produitRepository;
        this.restaurantRepository = restaurantRepository;
    }

    @Transactional(readOnly = true)
    public List<ProduitResponse> findAll() {
        return produitRepository.findAll().stream().map(RestaurantMapper::toResponse).toList();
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
        return produitRepository.findByRestaurantId(restaurantId).stream().map(RestaurantMapper::toResponse).toList();
    }

    public ProduitResponse create(ProduitRequest request) {
        if (request.restaurantId() == null) {
            throw new IllegalArgumentException("restaurantId is required to create a product");
        }
        Restaurant restaurant = restaurantRepository.findById(request.restaurantId())
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant", request.restaurantId()));

        if (produitRepository.existsByNomIgnoreCaseAndRestaurantId(request.nom(), request.restaurantId())) {
            throw new ConflictException("A product with name '" + request.nom() + "' already exists in this restaurant");
        }

        Produit produit = RestaurantMapper.toEntity(request);
        restaurant.addProduit(produit);
        return RestaurantMapper.toResponse(produitRepository.save(produit));
    }

    public ProduitResponse update(Long id, ProduitRequest request) {
        Produit produit = getProduit(id);
        Long restId = produit.getRestaurant() != null ? produit.getRestaurant().getId() : request.restaurantId();

        if (restId != null && produitRepository.existsByNomIgnoreCaseAndRestaurantIdAndIdNot(request.nom(), restId, id)) {
            throw new ConflictException("A product with name '" + request.nom() + "' already exists in this restaurant");
        }

        RestaurantMapper.updateEntity(produit, request);
        return RestaurantMapper.toResponse(produitRepository.save(produit));
    }

    public void delete(Long id) {
        Produit produit = getProduit(id);
        if (produit.getRestaurant() != null) {
            produit.getRestaurant().removeProduit(produit);
        }
        produitRepository.delete(produit);
    }

    public Produit getProduit(Long id) {
        return produitRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Produit", id));
    }
}