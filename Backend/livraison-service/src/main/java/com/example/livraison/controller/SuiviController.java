package com.example.livraison.controller;

import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import com.example.livraison.client.CommandeClient;
import com.example.livraison.client.UserClient;
import com.example.livraison.entity.*;
import com.example.livraison.repository.*;
import java.util.HashMap;
import java.util.Map;

@RestController
public class SuiviController {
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
    @GetMapping("/api/livraisons/suivi/{commandeId}")
    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public ResponseEntity<Map<String, Object>> suivi(@PathVariable("commandeId") Long commandeId,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String auth) {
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
        Map<String, Object> r = new HashMap<>();
        r.put("nom", (fiche.get("prenom") + " " + fiche.get("nom")).replace("null", "").trim());
        r.put("telephone", fiche.get("telephone"));
        r.put("vehicule", String.valueOf(livreur.getTypeVehicule()));
        r.put("photo", photos.findById(livreur.getId()).map(PhotoLivreur::getImage).orElse(""));
        return ResponseEntity.ok(r);
    }

    @GetMapping("/api/livreurs/me/photo")
    public Map<String, String> maPhoto(@RequestHeader(HttpHeaders.AUTHORIZATION) String auth) {
        return Map.of("image", photos.findById(maFiche(auth)).map(PhotoLivreur::getImage).orElse(""));
    }

    @PutMapping("/api/livreurs/me/photo")
    public void enregistrerPhoto(@RequestBody Map<String, String> corps,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String auth) {
        String image = corps.get("image");
        if (image == null || !image.startsWith("data:image/") || image.length() > 900000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Image invalide ou trop lourde");
        }
        photos.save(new PhotoLivreur(maFiche(auth), image));
    }

    private Long maFiche(String auth) {
        Long id = utilisateurs.getCurrentUser(auth).iduser();
        return livreurs.findAll().stream().filter(l -> id.equals(l.getClientid())).findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Cliquez d'abord sur « Je suis disponible »")).getId();
    }
}
