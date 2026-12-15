
package tn.esprit.restaurantmicroservice.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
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

    public RestaurantController(
            RestaurantService restaurantService,
            ProduitService produitService
    ) {
        this.restaurantService = restaurantService;
        this.produitService = produitService;
    }

    @GetMapping
    @Operation(summary = "List all restaurants")
    @ApiResponse(responseCode = "200", description = "List of restaurants")
    public List<RestaurantResponse> findAll() {
        return restaurantService.findAll();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a restaurant by id")
    public RestaurantResponse findById(
            @PathVariable Long id
    ) {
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
    public List<ProduitResponse> findProduitsByRestaurant(
            @PathVariable Long id
    ) {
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
    @GetMapping("/mes-restaurants")
    @Operation(summary = "List the restaurants of the connected restaurateur")
    public List<RestaurantResponse> mesRestaurants(@AuthenticationPrincipal Jwt jwt) {
        return restaurantService.findMesRestaurants(jwt);
    }
}
