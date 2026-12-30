package tn.esprit.restaurantmicroservice.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import tn.esprit.restaurantmicroservice.client.CommandeClient;
import tn.esprit.restaurantmicroservice.client.LivraisonClient;
import tn.esprit.restaurantmicroservice.client.PaiementClient;
import tn.esprit.restaurantmicroservice.dto.CommandeResponse;
import tn.esprit.restaurantmicroservice.dto.LivraisonResponse;
import tn.esprit.restaurantmicroservice.dto.PaiementResponse;
import tn.esprit.restaurantmicroservice.dto.ProduitRequest;
import tn.esprit.restaurantmicroservice.dto.ProduitResponse;
import tn.esprit.restaurantmicroservice.dto.RestaurantRequest;
import tn.esprit.restaurantmicroservice.dto.RestaurantResponse;
import tn.esprit.restaurantmicroservice.service.ProduitService;
import tn.esprit.restaurantmicroservice.service.RestaurantService;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/restaurants")
@Tag(name = "Restaurants", description = "Manage restaurants and their associated products")
public class RestaurantController {

    private final RestaurantService restaurantService;
    private final ProduitService produitService;
    private final CommandeClient commandeClient;
    private final LivraisonClient livraisonClient;
    private final PaiementClient paiementClient;

    public RestaurantController(
            RestaurantService restaurantService,
            ProduitService produitService,
            CommandeClient commandeClient,
            LivraisonClient livraisonClient,
            PaiementClient paiementClient
    ) {
        this.restaurantService = restaurantService;
        this.produitService = produitService;
        this.commandeClient = commandeClient;
        this.livraisonClient = livraisonClient;
        this.paiementClient = paiementClient;
    }

    @GetMapping
    @Operation(summary = "List all restaurants")
    @ApiResponse(responseCode = "200", description = "List of restaurants")
    public List<RestaurantResponse> findAll() {
        return restaurantService.findAll();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a restaurant by id")
    public RestaurantResponse findById(@PathVariable Long id) {
        return restaurantService.findById(id);
    }

    @PostMapping
    @Operation(summary = "Create a restaurant")
    @ApiResponse(responseCode = "201", description = "Restaurant created")
    public ResponseEntity<RestaurantResponse> create(
            @Valid @RequestBody RestaurantRequest request,
            @AuthenticationPrincipal Jwt jwt
    ) {
        RestaurantResponse created = restaurantService.create(request, jwt);

        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();

        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a restaurant")
    public RestaurantResponse update(
            @PathVariable Long id,
            @Valid @RequestBody RestaurantRequest request,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return restaurantService.update(id, request, jwt);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a restaurant")
    public ResponseEntity<Void> delete(
            @PathVariable Long id,
            @AuthenticationPrincipal Jwt jwt
    ) {
        restaurantService.delete(id, jwt);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/produits")
    @Operation(summary = "List all products for a specific restaurant")
    public List<ProduitResponse> findProduitsByRestaurant(@PathVariable Long id) {
        return produitService.findByRestaurant(id);
    }

    @PostMapping("/{id}/produits")
    @Operation(summary = "Add a new product to a restaurant")
    public RestaurantResponse addProduit(
            @PathVariable Long id,
            @Valid @RequestBody ProduitRequest request,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return restaurantService.addProduitToRestaurant(id, request, jwt);
    }

    @DeleteMapping("/{id}/produits/{produitId}")
    @Operation(summary = "Remove a product from a restaurant")
    public RestaurantResponse removeProduit(
            @PathVariable Long id,
            @PathVariable Long produitId,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return restaurantService.removeProduitFromRestaurant(id, produitId, jwt);
    }

    @org.springframework.web.bind.annotation.PatchMapping("/{id}/ouverture")
    public tn.esprit.restaurantmicroservice.dto.RestaurantResponse ouverture(
            @org.springframework.web.bind.annotation.PathVariable("id") Long id,
            @org.springframework.web.bind.annotation.RequestParam("ouvert") boolean ouvert,
            @org.springframework.security.core.annotation.AuthenticationPrincipal org.springframework.security.oauth2.jwt.Jwt jwt) {
        return restaurantService.changerOuverture(id, ouvert, jwt);
    }

    @GetMapping("/mes-restaurants")
    @Operation(summary = "List the restaurants of the connected restaurateur")
    public List<RestaurantResponse> mesRestaurants(@AuthenticationPrincipal Jwt jwt) {
        return restaurantService.findMesRestaurants(jwt);
    }

    // --- OpenFeign test endpoints ---

    @GetMapping("/{id}/commandes")
    @Operation(summary = "List orders for a restaurant via commande-service")
    public List<CommandeResponse> findCommandesByRestaurant(@PathVariable Long id) {
        return commandeClient.getAllCommandes(id);
    }

    @GetMapping("/{id}/commandes/{commandeId}")
    @Operation(summary = "Get a specific order via commande-service")
    public CommandeResponse findCommandeById(
            @PathVariable Long id,
            @PathVariable Long commandeId
    ) {
        return commandeClient.getCommandeById(commandeId);
    }

    @GetMapping("/{id}/livraisons/{livraisonId}")
    @Operation(summary = "Get a delivery by id via livraison-service")
    public LivraisonResponse findLivraisonById(
            @PathVariable Long id,
            @PathVariable Long livraisonId
    ) {
        return livraisonClient.getLivraisonById(livraisonId, id);
    }

    @PostMapping("/{id}/commandes/{commandeId}/livraisons")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a delivery for an order via livraison-service")
    public LivraisonResponse createLivraisonForCommande(
            @PathVariable Long id,
            @PathVariable Long commandeId
    ) {
        return livraisonClient.creerLivraisonPourCommande(commandeId);
    }

    @GetMapping("/{id}/commandes/{commandeId}/paiement")
    @Operation(summary = "Get payment details for an order via paiement-service")
    public List<PaiementResponse> findPaiementByCommande(
            @PathVariable Long id,
            @PathVariable Long commandeId
    ) {
        return paiementClient.findByCommande(commandeId);
    }
}