package com.example.livraison.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.constraints.Positive;
import com.example.livraison.dto.LivraisonResponse;
import com.example.livraison.service.LivraisonService;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/livraisons")
@CrossOrigin(origins = "*")
public class LivraisonController {

    private final LivraisonService livraisonService;

    public LivraisonController(LivraisonService livraisonService) {
        this.livraisonService = livraisonService;
    }

    @Operation(summary = "Lister les livraisons visibles", description = "Accès — ADMIN ou LIVREUR")
    @ApiResponse(responseCode = "200", description = "Requête réussie", useReturnTypeSchema = true)
    @GetMapping
    public ResponseEntity<List<LivraisonResponse>> getAll(
            @Parameter(hidden = true) @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
        return ResponseEntity.ok(
                livraisonService.getLivraisonsVisibles(authorization).stream()
                        .map(LivraisonResponse::from)
                        .toList());
    }

    @Operation(summary = "Consulter une livraison", description = "Accès — ADMIN ou LIVREUR")
    @ApiResponse(responseCode = "200", description = "Requête réussie", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "404", description = "Ressource introuvable")
    @GetMapping("/{id}")
    public ResponseEntity<LivraisonResponse> getById(
            @PathVariable @Positive Long id,
            @Parameter(hidden = true) @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {

        return ResponseEntity.ok(
                LivraisonResponse.from(
                        livraisonService.getLivraisonById(id, authorization)));
    }

    @Operation(summary = "Consulter la livraison d’un restaurant", description = "ADMIN ou RESTAURATEUR propriétaire")
    @GetMapping("/{id}/restaurant/{restaurantId}")
    public LivraisonResponse getForRestaurant(
            @PathVariable @Positive Long id,
            @PathVariable @Positive Long restaurantId,
            @Parameter(hidden = true) @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
        return LivraisonResponse.from(livraisonService.getForRestaurant(id, restaurantId, authorization));
    }

    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Affecter un livreur à une commande", description = "Accès — ADMIN")
    @ApiResponse(responseCode = "201", description = "Création réussie", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "404", description = "Ressource introuvable")
    @ApiResponse(responseCode = "409", description = "Conflit avec une fiche existante ou un état métier incompatible")
    @PostMapping("/commande/{commandeId}")
    public ResponseEntity<LivraisonResponse> creer(
            @PathVariable @Positive Long commandeId,
            @RequestParam(required = false) @Positive Long livreurId,
            @Parameter(hidden = true) @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {

        LivraisonResponse livraison = LivraisonResponse.from(
                livraisonService.creerLivraison(commandeId, livreurId, authorization));

        return ResponseEntity.status(HttpStatus.CREATED).body(livraison);
    }

    @Operation(summary = "Démarrer la livraison", description = "Accès — ADMIN ou LIVREUR affecté")
    @ApiResponse(responseCode = "200", description = "Requête réussie", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "404", description = "Ressource introuvable")
    @ApiResponse(responseCode = "409", description = "Conflit avec une fiche existante ou un état métier incompatible")
    @PatchMapping("/{id}/demarrer")
    public ResponseEntity<LivraisonResponse> demarrer(
            @PathVariable @Positive Long id,
            @Parameter(hidden = true) @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {

        return ResponseEntity.ok(
                LivraisonResponse.from(
                        livraisonService.demarrerLivraison(id, authorization)));
    }

    @Operation(summary = "Terminer la livraison", description = "Accès — ADMIN ou LIVREUR affecté")
    @ApiResponse(responseCode = "200", description = "Requête réussie", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "404", description = "Ressource introuvable")
    @ApiResponse(responseCode = "409", description = "Conflit avec une fiche existante ou un état métier incompatible")
    @PatchMapping("/{id}/terminer")
    public ResponseEntity<LivraisonResponse> terminer(
            @PathVariable @Positive Long id,
            @Parameter(hidden = true) @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {

        return ResponseEntity.ok(
                LivraisonResponse.from(
                        livraisonService.terminerLivraison(id, authorization)));
    }

}
