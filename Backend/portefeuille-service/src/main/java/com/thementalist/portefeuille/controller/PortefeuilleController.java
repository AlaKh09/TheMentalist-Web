package com.thementalist.portefeuille.controller;

import com.thementalist.portefeuille.dto.PortefeuilleRequest;
import com.thementalist.portefeuille.dto.PortefeuilleResponse;
import com.thementalist.portefeuille.service.AccesPortefeuilleService;
import com.thementalist.portefeuille.service.PortefeuilleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/portefeuilles")
@Tag(name = "Portefeuilles", description = "Portefeuilles des livreurs")
public class PortefeuilleController {
    private final PortefeuilleService portefeuilleService;

    private final AccesPortefeuilleService acces;

    public PortefeuilleController(PortefeuilleService portefeuilleService, AccesPortefeuilleService acces) {
        this.acces = acces;
        this.portefeuilleService = portefeuilleService;
    }

    @PostMapping
    @Operation(summary = "Créer le portefeuille d'un livreur")
    @ApiResponse(responseCode = "201", description = "Portefeuille créé")
    @ApiResponse(responseCode = "400", description = "Requête invalide")
    @ApiResponse(responseCode = "409", description = "Le livreur a déjà un portefeuille")
    public ResponseEntity<PortefeuilleResponse> creer(@Valid @RequestBody PortefeuilleRequest request) {
        PortefeuilleResponse portefeuille = portefeuilleService.creer(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{livreurId}")
                .buildAndExpand(portefeuille.livreurId())
                .toUri();
        return ResponseEntity.created(location).body(portefeuille);
    }

    @GetMapping
    @Operation(summary = "Lister les portefeuilles")
    @ApiResponse(responseCode = "200", description = "Liste des portefeuilles")
    public ResponseEntity<List<PortefeuilleResponse>> lister() {
        // LIVREUR : uniquement son portefeuille
        return ResponseEntity.ok(acces.filtrer(portefeuilleService.lister()));
    }

    @GetMapping("/{livreurId}")
    @Operation(summary = "Trouver le portefeuille d'un livreur")
    @ApiResponse(responseCode = "200", description = "Portefeuille trouvé")
    @ApiResponse(responseCode = "404", description = "Aucun portefeuille pour ce livreur")
    public ResponseEntity<PortefeuilleResponse> trouver(@PathVariable("livreurId") Long livreurId) {
        acces.verifier(livreurId);
        return ResponseEntity.ok(portefeuilleService.trouverParLivreur(livreurId));
    }

    @PostMapping("/{livreurId}/versement")
    public ResponseEntity<PortefeuilleResponse> verser(@PathVariable("livreurId") Long livreurId) {
        return ResponseEntity.ok(portefeuilleService.verser(livreurId));
    }

    @DeleteMapping("/{livreurId}")
    @Operation(summary = "Supprimer le portefeuille d'un livreur (seulement s'il n'a aucune transaction)")
    @ApiResponse(responseCode = "204", description = "Portefeuille supprimé")
    @ApiResponse(responseCode = "404", description = "Aucun portefeuille pour ce livreur")
    @ApiResponse(responseCode = "409", description = "Le portefeuille contient des transactions")
    public ResponseEntity<Void> supprimer(@PathVariable("livreurId") Long livreurId) {
        portefeuilleService.supprimer(livreurId);
        return ResponseEntity.noContent().build();
    }
}
