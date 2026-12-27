
package com.example.livraison.controller;

import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.http.HttpHeaders;
import com.example.livraison.client.UserClient;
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

    private final UserClient userClient;
    @org.springframework.beans.factory.annotation.Autowired
    private com.example.livraison.service.LivraisonService livraisonService;
    @org.springframework.beans.factory.annotation.Autowired
    private com.example.livraison.repository.LivraisonRepository livraisons;

    public LivreurController(LivreurService livreurService, UserClient userClient) {
        this.livreurService = livreurService;
        this.userClient = userClient;
    }

    // L'identite vient du jeton : un livreur ne peut obtenir que sa propre fiche
    @PatchMapping("/me/disponibilite")
    public Livreur changerDisponibilite(
            @RequestParam("statut") com.example.livraison.entity.StatutDisponibilite statut,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
        Long userId = userClient.getCurrentUser(authorization).iduser();
        // la fiche est créée si elle n'existe pas encore
        Livreur livreur = livreurService.getLivreurByClientId(userId).orElseGet(() -> {
            Livreur nouveau = new Livreur();
            nouveau.setClientid(userId);
            nouveau.setTypeVehicule(com.example.livraison.entity.TypeVehicule.MOTO);
            return livreurService.createLivreur(nouveau);
        });
        boolean disponible = statut == com.example.livraison.entity.StatutDisponibilite.DISPONIBLE;
        if (disponible && livraisons.existsByLivreur_IdAndStatutIn(livreur.getId(), List.of(
                com.example.livraison.entity.StatutLivraison.ASSIGNEE,
                com.example.livraison.entity.StatutLivraison.EN_COURS))) {
            throw new org.springframework.web.server.ResponseStatusException(
                    HttpStatus.CONFLICT, "Terminez d'abord la livraison en cours");
        }
        if (disponible) livraisonService.verifierNonBloque(livreur.getId(), authorization);
        livreur.setDisponible(disponible);
        return livreurService.updateLivreur(livreur.getId(), livreur);
    }

    @GetMapping("/me")
    public ResponseEntity<Livreur> getMaFiche(
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
        var moi = userClient.getCurrentUser(authorization);
        return livreurService.getLivreurByClientId(moi.iduser())
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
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
