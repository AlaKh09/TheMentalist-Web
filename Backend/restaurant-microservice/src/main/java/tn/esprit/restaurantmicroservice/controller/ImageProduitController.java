package tn.esprit.restaurantmicroservice.controller;

import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.restaurantmicroservice.client.UtilisateurClient;
import tn.esprit.restaurantmicroservice.entity.ImageProduit;
import tn.esprit.restaurantmicroservice.repository.ImageProduitRepository;
import tn.esprit.restaurantmicroservice.service.ProduitService;
import java.util.Map;

@RestController
@RequestMapping("/produits/{id}/image")
public class ImageProduitController {
    private final ImageProduitRepository images;
    private final ProduitService produits;
    private final UtilisateurClient utilisateurs;

    public ImageProduitController(ImageProduitRepository images, ProduitService produits, UtilisateurClient utilisateurs) {
        this.images = images;
        this.produits = produits;
        this.utilisateurs = utilisateurs;
    }

    @GetMapping
    public Map<String, String> lire(@PathVariable("id") Long id) {
        return Map.of("image", images.findById(id).map(ImageProduit::getImage).orElse(""));
    }

    @PutMapping
    @Transactional
    public void enregistrer(@PathVariable("id") Long id, @RequestBody Map<String, String> corps,
                            @AuthenticationPrincipal Jwt jwt) {
        String image = corps.get("image");
        if (image == null || !image.startsWith("data:image/") || image.length() > 900000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Image invalide ou trop lourde");
        }
        Map<?, ?> realm = jwt.getClaim("realm_access");
        boolean admin = realm != null && String.valueOf(realm.get("roles")).contains("ADMIN");
        var restaurant = produits.getProduit(id).getRestaurant();
        if (!admin && (restaurant == null
                || !restaurant.getPartenaireId().equals(utilisateurs.getUtilisateurConnecte(jwt).iduser()))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        images.save(new ImageProduit(id, image));
    }
}
