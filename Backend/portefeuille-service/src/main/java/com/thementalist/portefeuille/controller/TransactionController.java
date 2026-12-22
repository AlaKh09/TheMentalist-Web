package com.thementalist.portefeuille.controller;

import com.thementalist.portefeuille.dto.AjustementRequest;
import com.thementalist.portefeuille.dto.GainRequest;
import com.thementalist.portefeuille.dto.GainsResponse;
import com.thementalist.portefeuille.dto.RetraitRequest;
import com.thementalist.portefeuille.dto.TransactionResponse;
import com.thementalist.portefeuille.service.AccesPortefeuilleService;
import com.thementalist.portefeuille.service.PortefeuilleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/portefeuilles/{livreurId}")
@Tag(name = "Transactions", description = "Journal des transactions : gains, retraits, ajustements")
public class TransactionController {
    private final PortefeuilleService portefeuilleService;

    private final AccesPortefeuilleService acces;

    public TransactionController(PortefeuilleService portefeuilleService, AccesPortefeuilleService acces) {
        this.acces = acces;
        this.portefeuilleService = portefeuilleService;
    }

    @GetMapping("/transactions")
    @Operation(summary = "Lister les transactions d'un livreur (plus récentes d'abord)")
    @ApiResponse(responseCode = "200", description = "Liste des transactions")
    @ApiResponse(responseCode = "404", description = "Aucun portefeuille pour ce livreur")
    public ResponseEntity<List<TransactionResponse>> lister(@PathVariable("livreurId") Long livreurId) {
        acces.verifier(livreurId);
        return ResponseEntity.ok(portefeuilleService.transactions(livreurId));
    }

    @GetMapping("/transactions/{id}")
    @Operation(summary = "Trouver une transaction d'un livreur")
    @ApiResponse(responseCode = "200", description = "Transaction trouvée")
    @ApiResponse(responseCode = "404", description = "Portefeuille ou transaction introuvable")
    public ResponseEntity<TransactionResponse> trouver(
            @PathVariable("livreurId") Long livreurId,
            @PathVariable("id") Long id
    ) {
        acces.verifier(livreurId);
        return ResponseEntity.ok(portefeuilleService.transaction(livreurId, id));
    }

    @GetMapping("/gains")
    @Operation(summary = "Total et nombre des gains de livraison, sur une période optionnelle")
    @ApiResponse(responseCode = "200", description = "Gains du livreur")
    @ApiResponse(responseCode = "400", description = "Dates invalides (format ISO attendu, début avant fin)")
    @ApiResponse(responseCode = "404", description = "Aucun portefeuille pour ce livreur")
    public ResponseEntity<GainsResponse> gains(
            @PathVariable("livreurId") Long livreurId,
            @Parameter(description = "Début, ex. 2026-12-01T00:00:00")
            @RequestParam(name = "debut", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime debut,
            @Parameter(description = "Fin, ex. 2026-12-31T23:59:59")
            @RequestParam(name = "fin", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fin
    ) {
        acces.verifier(livreurId);
        return ResponseEntity.ok(portefeuilleService.gains(livreurId, debut, fin));
    }

    @PostMapping("/gains")
    @Operation(summary = "Créditer le gain d'une livraison (crée le portefeuille si besoin, une seule fois par livraison)")
    @ApiResponse(responseCode = "201", description = "Gain crédité")
    @ApiResponse(responseCode = "200", description = "Livraison déjà créditée : transaction existante renvoyée")
    @ApiResponse(responseCode = "400", description = "Requête invalide")
    public ResponseEntity<TransactionResponse> crediterGain(
            @PathVariable("livreurId") Long livreurId,
            @Valid @RequestBody GainRequest request
    ) {
        PortefeuilleService.GainResultat resultat =
                portefeuilleService.crediterGain(livreurId, request.livraisonId(), request.montant());
        if (!resultat.nouveau()) {
            return ResponseEntity.ok(resultat.transaction());
        }
        return creee(livreurId, resultat.transaction());
    }

    @PostMapping("/retraits")
    @Operation(summary = "Retirer de l'argent du portefeuille")
    @ApiResponse(responseCode = "201", description = "Retrait effectué")
    @ApiResponse(responseCode = "400", description = "Montant invalide")
    @ApiResponse(responseCode = "404", description = "Portefeuille ou livreur introuvable")
    @ApiResponse(responseCode = "409", description = "Solde insuffisant ou livreur bloqué")
    @ApiResponse(responseCode = "503", description = "Service utilisateur indisponible")
    public ResponseEntity<TransactionResponse> retirer(
            @PathVariable("livreurId") Long livreurId,
            @Valid @RequestBody RetraitRequest request
    ) {
        acces.verifier(livreurId);
        return creee(livreurId, portefeuilleService.retirer(livreurId, request));
    }

    @PostMapping("/ajustements")
    @Operation(summary = "Ajuster le solde (montant positif ou négatif, avec un motif)")
    @ApiResponse(responseCode = "201", description = "Ajustement enregistré")
    @ApiResponse(responseCode = "400", description = "Montant nul ou motif vide")
    @ApiResponse(responseCode = "404", description = "Aucun portefeuille pour ce livreur")
    @ApiResponse(responseCode = "409", description = "Le solde deviendrait négatif")
    public ResponseEntity<TransactionResponse> ajuster(
            @PathVariable("livreurId") Long livreurId,
            @Valid @RequestBody AjustementRequest request
    ) {
        return creee(livreurId, portefeuilleService.ajuster(livreurId, request));
    }

    private ResponseEntity<TransactionResponse> creee(Long livreurId, TransactionResponse transaction) {
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/portefeuilles/{livreurId}/transactions/{id}")
                .buildAndExpand(livreurId, transaction.id())
                .toUri();
        return ResponseEntity.status(HttpStatus.CREATED).location(location).body(transaction);
    }
}
