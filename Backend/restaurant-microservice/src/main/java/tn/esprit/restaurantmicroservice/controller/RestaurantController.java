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

    public RestaurantController(RestaurantService restaurantService, ProduitService produitService) {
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
    @ApiResponse(responseCode = "200", description = "Restaurant found")
    @ApiResponse(responseCode = "404", description = "Restaurant not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public RestaurantResponse findById(@Parameter(description = "Restaurant id", example = "1") @PathVariable Long id) {
        return restaurantService.findById(id);
    }

    @PostMapping
    @Operation(summary = "Create a restaurant", description = "Initial list of products can optionally be included in the body.")
    @ApiResponse(responseCode = "201", description = "Restaurant created")
    @ApiResponse(responseCode = "400", description = "Invalid input",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Email already used",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<RestaurantResponse> create(@Valid @RequestBody RestaurantRequest request) {
        RestaurantResponse created = restaurantService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a restaurant")
    @ApiResponse(responseCode = "200", description = "Restaurant updated")
    @ApiResponse(responseCode = "400", description = "Invalid input",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Restaurant not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Email already used",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public RestaurantResponse update(@Parameter(description = "Restaurant id", example = "1") @PathVariable Long id,
                                     @Valid @RequestBody RestaurantRequest request) {
        return restaurantService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a restaurant", description = "Cascades and deletes all associated products.")
    @ApiResponse(responseCode = "204", description = "Restaurant deleted")
    @ApiResponse(responseCode = "404", description = "Restaurant not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Void> delete(@Parameter(description = "Restaurant id", example = "1") @PathVariable Long id) {
        restaurantService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/produits")
    @Operation(summary = "List all products for a specific restaurant")
    @ApiResponse(responseCode = "200", description = "List of products")
    @ApiResponse(responseCode = "404", description = "Restaurant not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public List<ProduitResponse> findProduitsByRestaurant(@Parameter(description = "Restaurant id", example = "1") @PathVariable Long id) {
        return produitService.findByRestaurant(id);
    }

    @PostMapping("/{id}/produits")
    @Operation(summary = "Add a new product to a restaurant")
    @ApiResponse(responseCode = "200", description = "Product added")
    @ApiResponse(responseCode = "404", description = "Restaurant not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public RestaurantResponse addProduit(@Parameter(description = "Restaurant id", example = "1") @PathVariable Long id,
                                         @Valid @RequestBody ProduitRequest request) {
        return restaurantService.addProduitToRestaurant(id, request);
    }

    @DeleteMapping("/{id}/produits/{produitId}")
    @Operation(summary = "Remove a product from a restaurant")
    @ApiResponse(responseCode = "200", description = "Product removed")
    @ApiResponse(responseCode = "404", description = "Restaurant or product not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public RestaurantResponse removeProduit(@Parameter(description = "Restaurant id", example = "1") @PathVariable Long id,
                                            @Parameter(description = "Produit id", example = "1") @PathVariable Long produitId) {
        return restaurantService.removeProduitFromRestaurant(id, produitId);
    }
}