package com.thementalist.commande.controller;

import com.thementalist.commande.dto.AnnulationRequest;
import com.thementalist.commande.dto.AnnulationResponse;
import com.thementalist.commande.dto.CommandeResponse;
import com.thementalist.commande.service.AnnulationCommandeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * "/annulations" est un chemin fixe : Spring le préfère toujours à "/{id}"
 * de CommandeController, donc pas de conflit avec GET /api/commandes/{id}.
 */
@RestController
@RequestMapping("/api/commandes")
@Tag(name = "Annulations", description = "Annulations de commandes")
public class AnnulationCommandeController {
    private final AnnulationCommandeService annulationService;

    public AnnulationCommandeController(AnnulationCommandeService annulationService) {
        this.annulationService = annulationService;
    }

    @GetMapping("/annulations")
    @Operation(summary = "Lister toutes les annulations")
    @ApiResponse(responseCode = "200", description = "Liste des annulations")
    public ResponseEntity<List<AnnulationResponse>> lister() {
        return ResponseEntity.ok(annulationService.lister());
    }

    @GetMapping("/{commandeId}/annulation")
    @Operation(summary = "Consulter l'annulation d'une commande")
    @ApiResponse(responseCode = "200", description = "Motif et date d'annulation")
    @ApiResponse(responseCode = "404", description = "Commande ou annulation introuvable")
    public ResponseEntity<AnnulationResponse> trouver(@PathVariable("commandeId") Long commandeId) {
        return ResponseEntity.ok(annulationService.trouver(commandeId));
    }

    @PostMapping("/{commandeId}/annulation")
    @Operation(summary = "Annuler une commande")
    @ApiResponse(responseCode = "200", description = "Commande annulée")
    @ApiResponse(responseCode = "404", description = "Commande introuvable")
    @ApiResponse(responseCode = "409", description = "Annulation impossible")
    public ResponseEntity<CommandeResponse> annuler(
            @PathVariable("commandeId") Long commandeId,
            @Valid @RequestBody AnnulationRequest request
    ) {
        return ResponseEntity.ok(annulationService.annuler(commandeId, request.motif()));
    }

    @PutMapping("/{commandeId}/annulation")
    @Operation(summary = "Modifier le motif d'une annulation")
    @ApiResponse(responseCode = "200", description = "Motif modifié")
    @ApiResponse(responseCode = "400", description = "Motif vide")
    @ApiResponse(responseCode = "404", description = "Commande ou annulation introuvable")
    public ResponseEntity<AnnulationResponse> modifierMotif(
            @PathVariable("commandeId") Long commandeId,
            @Valid @RequestBody AnnulationRequest request
    ) {
        return ResponseEntity.ok(annulationService.modifierMotif(commandeId, request.motif()));
    }
}
