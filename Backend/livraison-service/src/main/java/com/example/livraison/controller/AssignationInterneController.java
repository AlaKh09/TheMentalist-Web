package com.example.livraison.controller;

import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.beans.factory.annotation.Value;
import com.example.livraison.service.LivraisonService;

@RestController
public class AssignationInterneController {
    private final LivraisonService service;
    private final String cle;

    public AssignationInterneController(LivraisonService service,
            @Value("${foodexpress.cle-interne:fx-interne-dev}") String cle) {
        this.service = service;
        this.cle = cle;
    }

    @GetMapping("/interne/livraisons/{commandeId}/livreur")
    public java.util.Map<String, Object> livreur(@PathVariable("commandeId") Long commandeId,
            @RequestHeader("X-Cle-Interne") String recue) {
        if (!cle.equals(recue)) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        Long id = service.utilisateurLivreur(commandeId);
        return id == null ? java.util.Map.of() : java.util.Map.of("userId", id);
    }

    @PostMapping("/interne/livraisons/{commandeId}/abandon")
    public void abandonner(@PathVariable("commandeId") Long commandeId, @RequestHeader("X-Cle-Interne") String recue) {
        if (!cle.equals(recue)) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        service.abandonnerPourCommande(commandeId);
    }

    @PostMapping("/interne/livraisons/{commandeId}/auto")
    public void assigner(@PathVariable("commandeId") Long commandeId, @RequestHeader("X-Cle-Interne") String recue) {
        if (!cle.equals(recue)) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        service.assignerAutomatiquement(commandeId, cle);
    }
}
