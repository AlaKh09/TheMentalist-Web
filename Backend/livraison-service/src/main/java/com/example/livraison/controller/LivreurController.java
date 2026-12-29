package com.example.livraison.controller;

import com.example.livraison.dto.LivreurRequest;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import com.example.livraison.dto.LivreurResponse;
import com.example.livraison.entity.StatutDisponibilite;
import com.example.livraison.service.LivreurService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.constraints.Positive;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/livreurs")
@CrossOrigin(origins = "*")
public class LivreurController {
    private final LivreurService service;

    public LivreurController(LivreurService service) {
        this.service = service;
    }

    @Operation(summary = "Déclarer ma disponibilité", description = "Accès — LIVREUR")
    @ApiResponse(responseCode = "200", description = "Requête réussie", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "409", description = "Conflit avec une fiche existante ou un état métier incompatible")
    @PatchMapping("/me/disponibilite")
    public LivreurResponse changerDisponibilite(@RequestParam("statut") StatutDisponibilite statut,
            @Parameter(hidden = true) @RequestHeader(HttpHeaders.AUTHORIZATION) String auth) {
        return service.changerDisponibilite(statut, auth);
    }

    @Operation(summary = "Consulter ma fiche", description = "Accès — LIVREUR")
    @ApiResponse(responseCode = "200", description = "Requête réussie", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "404", description = "Ressource introuvable")
    @GetMapping("/me")
    public LivreurResponse getMaFiche(@Parameter(hidden = true) @RequestHeader(HttpHeaders.AUTHORIZATION) String auth) {
        return service.maFiche(auth);
    }

    @Operation(summary = "Lister les livreurs", description = "Accès — ADMIN")
    @ApiResponse(responseCode = "200", description = "Requête réussie", useReturnTypeSchema = true)
    @GetMapping
    public List<LivreurResponse> getAllLivreurs() {
        return service.getAllLivreurs();
    }

    @Operation(summary = "Consulter une fiche livreur", description = "ADMIN pour toute fiche, LIVREUR uniquement pour sa propre fiche")
    @ApiResponse(responseCode = "200", description = "Requête réussie", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "404", description = "Ressource introuvable")
    @GetMapping("/{id}")
    public LivreurResponse getLivreurById(@PathVariable("id") @Positive Long id,
            @Parameter(hidden = true) JwtAuthenticationToken utilisateur) {
        return service.getLivreurById(id, utilisateur);
    }

    @Operation(summary = "Rechercher un livreur par compte utilisateur", description = "Accès — ADMIN")
    @ApiResponse(responseCode = "200", description = "Requête réussie", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "404", description = "Ressource introuvable")
    @GetMapping("/client/{clientid}")
    public LivreurResponse getLivreurByClientId(@PathVariable("clientid") @Positive Long clientid) {
        return service.getLivreurByClientId(clientid);
    }

    @Operation(summary = "Créer une fiche livreur", description = "Accès — ADMIN")
    @ApiResponse(responseCode = "201", description = "Création réussie", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "409", description = "Conflit avec une fiche existante ou un état métier incompatible")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public LivreurResponse createLivreur(@Valid @RequestBody LivreurRequest demande,
            @Parameter(hidden = true) @RequestHeader(HttpHeaders.AUTHORIZATION) String auth) {
        return service.enregistrer(null, demande, auth);
    }

    @Operation(summary = "Remplacer la fiche du livreur", description = "Accès — ADMIN")
    @ApiResponse(responseCode = "200", description = "Requête réussie", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "404", description = "Ressource introuvable")
    @ApiResponse(responseCode = "409", description = "Conflit avec une fiche existante ou un état métier incompatible")
    @PutMapping("/{id}")
    public LivreurResponse updateLivreur(@PathVariable("id") @Positive Long id,
            @Valid @RequestBody LivreurRequest demande,
            @Parameter(hidden = true) @RequestHeader(HttpHeaders.AUTHORIZATION) String auth) {
        return service.enregistrer(id, demande, auth);
    }

    @Operation(summary = "Supprimer une fiche sans livraison liée", description = "Accès — ADMIN")
    @ApiResponse(responseCode = "204", description = "Fiche supprimée")
    @ApiResponse(responseCode = "404", description = "Ressource introuvable")
    @ApiResponse(responseCode = "409", description = "Conflit avec une fiche existante ou un état métier incompatible")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteLivreur(@PathVariable("id") @Positive Long id) {
        service.deleteLivreur(id);
    }
}
