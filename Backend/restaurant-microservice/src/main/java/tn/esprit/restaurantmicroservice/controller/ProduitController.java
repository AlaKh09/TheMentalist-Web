package tn.esprit.restaurantmicroservice.controller;

import tn.esprit.restaurantmicroservice.dto.ProduitRequest;
import tn.esprit.restaurantmicroservice.dto.ProduitResponse;
import tn.esprit.restaurantmicroservice.service.ProduitService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/produits")
public class ProduitController {

    private final ProduitService produitService;

    public ProduitController(ProduitService produitService) {
        this.produitService = produitService;
    }

    // =========================
    // GET : afficher tous les produits
    // Public
    // =========================
    @GetMapping
    public ResponseEntity<List<ProduitResponse>> findAll() {
        return ResponseEntity.ok(produitService.findAll());
    }

    // =========================
    // GET : afficher un produit
    // Public
    // =========================
    @GetMapping("/{id}")
    public ResponseEntity<ProduitResponse> findById(@PathVariable Long id) {
        return ResponseEntity.ok(produitService.findById(id));
    }

    // =========================
    // POST : ajouter un produit
    // RESTAURATEUR ou ADMIN
    // =========================
    @PostMapping
    public ResponseEntity<ProduitResponse> create(
            @Valid @RequestBody ProduitRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        ProduitResponse response = produitService.create(request, jwt);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // =========================
    // PUT : modifier un produit
    // RESTAURATEUR propriétaire ou ADMIN
    // =========================
    @PutMapping("/{id}")
    public ResponseEntity<ProduitResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody ProduitRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        ProduitResponse response = produitService.update(id, request, jwt);

        return ResponseEntity.ok(response);
    }

    // =========================
    // DELETE : supprimer un produit
    // RESTAURATEUR propriétaire ou ADMIN
    // =========================
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @PathVariable Long id,
            @AuthenticationPrincipal Jwt jwt) {

        produitService.delete(id, jwt);

        return ResponseEntity.noContent().build();
    }
}