package com.thementalist.commande.controller;

import com.thementalist.commande.dto.LigneRequest;
import com.thementalist.commande.dto.LigneResponse;
import com.thementalist.commande.service.LigneCommandeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/commandes/{commandeId}/lignes")
@Tag(name = "Lignes de commande", description = "Produits d'une commande")
public class LigneCommandeController {
    private final LigneCommandeService ligneService;

    public LigneCommandeController(LigneCommandeService ligneService) {
        this.ligneService = ligneService;
    }

    @GetMapping
    @Operation(summary = "Lister les lignes d'une commande")
    @ApiResponse(responseCode = "200", description = "Lignes de la commande")
    @ApiResponse(responseCode = "404", description = "Commande introuvable")
    public ResponseEntity<List<LigneResponse>> lister(@PathVariable("commandeId") Long commandeId) {
        return ResponseEntity.ok(ligneService.lister(commandeId));
    }

    @GetMapping("/{ligneId}")
    @Operation(summary = "Trouver une ligne de commande")
    @ApiResponse(responseCode = "200", description = "Ligne trouvée")
    @ApiResponse(responseCode = "404", description = "Commande ou ligne introuvable")
    public ResponseEntity<LigneResponse> trouver(
            @PathVariable("commandeId") Long commandeId,
            @PathVariable("ligneId") Long ligneId
    ) {
        return ResponseEntity.ok(ligneService.trouver(commandeId, ligneId));
    }

    @PostMapping
    @Operation(summary = "Ajouter une ligne à une commande (statut CREEE uniquement)")
    @ApiResponse(responseCode = "201", description = "Ligne ajoutée, montant total recalculé")
    @ApiResponse(responseCode = "400", description = "Requête invalide")
    @ApiResponse(responseCode = "404", description = "Commande introuvable")
    @ApiResponse(responseCode = "409", description = "Commande non modifiable (statut différent de CREEE)")
    @ApiResponse(responseCode = "422", description = "Produit introuvable, indisponible ou d'un autre restaurant")
    public ResponseEntity<LigneResponse> ajouter(
            @PathVariable("commandeId") Long commandeId,
            @Valid @RequestBody LigneRequest request
    ) {
        LigneResponse ligne = ligneService.ajouter(commandeId, request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{ligneId}")
                .buildAndExpand(ligne.id())
                .toUri();
        return ResponseEntity.created(location).body(ligne);
    }

    @PutMapping("/{ligneId}")
    @Operation(summary = "Modifier la quantité d'une ligne (statut CREEE uniquement)")
    @ApiResponse(responseCode = "200", description = "Quantité modifiée, montant total recalculé")
    @ApiResponse(responseCode = "400", description = "Requête invalide")
    @ApiResponse(responseCode = "404", description = "Commande ou ligne introuvable")
    @ApiResponse(responseCode = "409", description = "Commande non modifiable (statut différent de CREEE)")
    @ApiResponse(responseCode = "422", description = "Le produit de la ligne ne peut pas être changé")
    public ResponseEntity<LigneResponse> modifier(
            @PathVariable("commandeId") Long commandeId,
            @PathVariable("ligneId") Long ligneId,
            @Valid @RequestBody LigneRequest request
    ) {
        return ResponseEntity.ok(ligneService.modifier(commandeId, ligneId, request));
    }

    @DeleteMapping("/{ligneId}")
    @Operation(summary = "Supprimer une ligne (statut CREEE uniquement, pas la dernière)")
    @ApiResponse(responseCode = "204", description = "Ligne supprimée, montant total recalculé")
    @ApiResponse(responseCode = "404", description = "Commande ou ligne introuvable")
    @ApiResponse(responseCode = "409", description = "Commande non modifiable ou dernière ligne")
    public ResponseEntity<Void> supprimer(
            @PathVariable("commandeId") Long commandeId,
            @PathVariable("ligneId") Long ligneId
    ) {
        ligneService.supprimer(commandeId, ligneId);
        return ResponseEntity.noContent().build();
    }
}
