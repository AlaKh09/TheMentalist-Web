package com.example.livraison.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import com.example.livraison.client.CommandeClient;
import com.example.livraison.client.UserClient;
import com.example.livraison.entity.*;
import com.example.livraison.repository.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.Map;

@RestController
public class SuiviController {
    public record FicheSuivi(String nom, String telephone, String vehicule, String photo) {}
    public record Photo(String image) {}
    public record PhotoRequest(@io.swagger.v3.oas.annotations.media.Schema(example = "data:image/gif;base64,R0lGODlhAQABAIAAAAAAAP///ywAAAAAAQABAAACAUwAOw==") @NotBlank @Size(max = 900000) @Pattern(regexp = "data:image/.+") String image) {}

    private final LivraisonRepository livraisons;
    private final LivreurRepository livreurs;
    private final PhotoLivreurRepository photos;
    private final CommandeClient commandes;
    private final UserClient utilisateurs;

    @org.springframework.beans.factory.annotation.Autowired
    private com.example.livraison.client.InterneClients internes;

    public SuiviController(LivraisonRepository livraisons, LivreurRepository livreurs, PhotoLivreurRepository photos,
                           CommandeClient commandes, UserClient utilisateurs) {
        this.livraisons = livraisons;
        this.livreurs = livreurs;
        this.photos = photos;
        this.commandes = commandes;
        this.utilisateurs = utilisateurs;
    }

    /** Infos du livreur, pour le client de la commande, tant que la livraison est en cours. */
    @Operation(summary = "Consulter le livreur de la commande", description = "Accès — CLIENT propriétaire ou ADMIN")
    @ApiResponse(responseCode = "200", description = "Requête réussie", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "204", description = "Aucune livraison active")
    @ApiResponse(responseCode = "404", description = "Ressource introuvable")
    @GetMapping("/api/livraisons/suivi/{commandeId}")
    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public ResponseEntity<FicheSuivi> suivi(@PathVariable("commandeId") @Positive Long commandeId,
            @Parameter(hidden = true) @RequestHeader(HttpHeaders.AUTHORIZATION) String auth) {
        var moi = utilisateurs.getCurrentUser(auth);
        Object client = internes.commande(commandeId).get("clientId");
        if (!"ADMIN".equals(moi.role()) && !(client instanceof Number n && n.longValue() == moi.iduser())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        var livraison = livraisons.findAll().stream()
                .filter(l -> l.getCommandeId().equals(commandeId)
                        && l.getStatut() != StatutLivraison.ANNULEE)
                .findFirst();
        if (livraison.isEmpty()) return ResponseEntity.noContent().build();
        Livreur livreur = livraison.get().getLivreur();
        Map<String, Object> fiche = internes.contact(livreur.getClientid());
        String nom = (fiche.get("prenom") + " " + fiche.get("nom")).replace("null", "").trim();
        return ResponseEntity.ok(new FicheSuivi(nom, java.util.Objects.toString(fiche.get("telephone"), null),
                String.valueOf(livreur.getTypeVehicule()), photos.findById(livreur.getId()).map(PhotoLivreur::getImage).orElse("")));
    }

    @Operation(summary = "Lire ma photo", description = "Accès — LIVREUR")
    @ApiResponse(responseCode = "200", description = "Requête réussie", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "404", description = "Ressource introuvable")
    @GetMapping("/api/livreurs/me/photo")
    public Photo maPhoto(@Parameter(hidden = true) @RequestHeader(HttpHeaders.AUTHORIZATION) String auth) {
        return new Photo(photos.findById(maFiche(auth)).map(PhotoLivreur::getImage).orElse(""));
    }

    @Operation(summary = "Enregistrer ma photo au format data URL", description = "Accès — LIVREUR")
    @ApiResponse(responseCode = "200", description = "Photo enregistrée")
    @ApiResponse(responseCode = "404", description = "Ressource introuvable")
    @PutMapping("/api/livreurs/me/photo")
    public void enregistrerPhoto(@Valid @RequestBody PhotoRequest corps,
            @Parameter(hidden = true) @RequestHeader(HttpHeaders.AUTHORIZATION) String auth) {
        photos.save(new PhotoLivreur(maFiche(auth), corps.image()));
    }

    private Long maFiche(String auth) {
        Long id = utilisateurs.getCurrentUser(auth).iduser();
        return livreurs.findAll().stream().filter(l -> id.equals(l.getClientid())).findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Cliquez d'abord sur « Je suis disponible »")).getId();
    }
}
