
package com.example.livraison.controller;

import com.example.livraison.entity.Livreur;
import com.example.livraison.service.LivreurService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/livreurs")
@CrossOrigin(origins = "*")
public class LivreurController {

    private final LivreurService livreurService;

    public LivreurController(LivreurService livreurService) {
        this.livreurService = livreurService;
    }

    // GET ALL
    @GetMapping
    public ResponseEntity<List<Livreur>> getAllLivreurs() {
        return ResponseEntity.ok(livreurService.getAllLivreurs());
    }

    // GET BY ID
    @GetMapping("/{id}")
    public ResponseEntity<Livreur> getLivreurById(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                livreurService.getLivreurById(id)
        );
    }

    // GET BY CLIENT ID
    @GetMapping("/client/{clientid}")
    public ResponseEntity<Livreur> getLivreurByClientId(
            @PathVariable Long clientid) {

        var result = livreurService.getLivreurByClientId(clientid);

        return result
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // CREATE
    @PostMapping
    public ResponseEntity<Livreur> createLivreur(
            @RequestBody Livreur livreur) {

        Livreur created = livreurService.createLivreur(livreur);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(created);
    }

    // UPDATE
    @PutMapping("/{id}")
    public ResponseEntity<Livreur> updateLivreur(
            @PathVariable Long id,
            @RequestBody Livreur livreur) {

        return ResponseEntity.ok(
                livreurService.updateLivreur(id, livreur)
        );
    }

    // DELETE
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteLivreur(
            @PathVariable Long id) {

        livreurService.deleteLivreur(id);

        return ResponseEntity.noContent().build();
    }
}
