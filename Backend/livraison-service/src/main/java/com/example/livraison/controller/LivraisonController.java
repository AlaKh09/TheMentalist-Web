
package com.example.livraison.controller;

import com.example.livraison.entity.Livraison;
import com.example.livraison.service.LivraisonService;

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

    @GetMapping
    public ResponseEntity<List<Livraison>> getAll() {
        return ResponseEntity.ok(
                livraisonService.getAllLivraisons());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Livraison> getById(
            @PathVariable Long id) {
        return ResponseEntity.ok(
                livraisonService.getLivraisonById(id));
    }

    @PostMapping("/commande/{commandeId}")
    public ResponseEntity<Livraison> creer(
            @PathVariable Long commandeId) {

        Livraison livraison =
                livraisonService.creerLivraison(commandeId);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(livraison);
    }

    @PatchMapping("/{id}/terminer")
    public ResponseEntity<Livraison> terminer(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                livraisonService.terminerLivraison(id));
    }
}
