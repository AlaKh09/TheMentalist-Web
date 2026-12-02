package com.thementalist.commande.controller;

import com.thementalist.commande.dto.AnnulationRequest;
import com.thementalist.commande.dto.CommandeRequest;
import com.thementalist.commande.dto.CommandeResponse;
import com.thementalist.commande.dto.StatutRequest;
import com.thementalist.commande.service.CommandeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/commandes")
@Tag(name = "Commandes", description = "Gestion des commandes")
public class CommandeController {
    private final CommandeService commandeService;

    public CommandeController(CommandeService commandeService) {
        this.commandeService = commandeService;
    }

    @PostMapping
    @Operation(summary = "Créer une commande")
    @ApiResponse(responseCode = "201", description = "Commande créée")
    @ApiResponse(responseCode = "400", description = "Requête invalide")
    @ApiResponse(responseCode = "422", description = "Commande invalide")
    public ResponseEntity<CommandeResponse> creer(@Valid @RequestBody CommandeRequest request) {
        CommandeResponse commande = commandeService.creer(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(commande.id())
                .toUri();
        return ResponseEntity.created(location).body(commande);
    }

    @GetMapping
    @Operation(summary = "Lister les commandes")
    @ApiResponse(responseCode = "200", description = "Liste des commandes")
    public ResponseEntity<List<CommandeResponse>> lister(
            @RequestParam(name = "clientId", required = false) Long clientId,
            @RequestParam(name = "restaurantId", required = false) Long restaurantId
    ) {
        return ResponseEntity.ok(commandeService.lister(clientId, restaurantId));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Trouver une commande")
    @ApiResponse(responseCode = "200", description = "Commande trouvée")
    @ApiResponse(responseCode = "404", description = "Commande introuvable")
    public ResponseEntity<CommandeResponse> trouver(@PathVariable("id") Long id) {
        return ResponseEntity.ok(commandeService.trouver(id));
    }

    @PatchMapping("/{id}/statut")
    @Operation(summary = "Modifier le statut d'une commande")
    @ApiResponse(responseCode = "200", description = "Statut modifié")
    @ApiResponse(responseCode = "404", description = "Commande introuvable")
    @ApiResponse(responseCode = "409", description = "Transition de statut invalide")
    public ResponseEntity<CommandeResponse> changerStatut(
            @PathVariable("id") Long id,
            @Valid @RequestBody StatutRequest request
    ) {
        return ResponseEntity.ok(commandeService.changerStatut(id, request.statut()));
    }

    @PostMapping("/{id}/annulation")
    @Operation(summary = "Annuler une commande")
    @ApiResponse(responseCode = "200", description = "Commande annulée")
    @ApiResponse(responseCode = "404", description = "Commande introuvable")
    @ApiResponse(responseCode = "409", description = "Annulation impossible")
    public ResponseEntity<CommandeResponse> annuler(
            @PathVariable("id") Long id,
            @Valid @RequestBody AnnulationRequest request
    ) {
        return ResponseEntity.ok(commandeService.annuler(id, request.motif()));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer une commande")
    @ApiResponse(responseCode = "204", description = "Commande supprimée")
    @ApiResponse(responseCode = "404", description = "Commande introuvable")
    public ResponseEntity<Void> supprimer(@PathVariable("id") Long id) {
        commandeService.supprimer(id);
        return ResponseEntity.noContent().build();
    }
}
