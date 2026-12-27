package tn.esprit.restaurantmicroservice.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.restaurantmicroservice.entity.Produit;
import tn.esprit.restaurantmicroservice.repository.ProduitRepository;
import java.util.List;

/** Appele uniquement par commande-service (cle interne). Tout ou rien. */
@RestController
@RequestMapping("/interne/stock")
public class StockController {
    public record Ligne(Long produitId, int quantite) {}

    private final ProduitRepository repo;
    private final String cle;

    public StockController(ProduitRepository repo,
                           @Value("${foodexpress.cle-interne:fx-interne-dev}") String cle) {
        this.repo = repo;
        this.cle = cle;
    }

    @PostMapping("/reserver")
    @Transactional
    public void reserver(@RequestHeader("X-Cle-Interne") String recue, @RequestBody List<Ligne> lignes) {
        verifier(recue);
        for (Ligne l : lignes) {
            // decrement atomique : echoue si le stock est insuffisant
            if (l.quantite() <= 0 || repo.retirerStock(l.produitId(), l.quantite()) == 0) {
                throw new tn.esprit.restaurantmicroservice.exception.ConflictException("Stock insuffisant");
            }
            Produit p = repo.findById(l.produitId()).orElseThrow();
            if (p.getRestaurant() == null
                    || p.getRestaurant().getStatut() != tn.esprit.restaurantmicroservice.enums.StatutRestaurant.OUVERT) {
                throw new tn.esprit.restaurantmicroservice.exception.ConflictException("Restaurant fermé");
            }
            p.setQuantite(p.getQuantite()); // recalcule le statut
        }
    }

    @PostMapping("/liberer")
    @Transactional
    public void liberer(@RequestHeader("X-Cle-Interne") String recue, @RequestBody List<Ligne> lignes) {
        verifier(recue);
        for (Ligne l : lignes) {
            repo.findById(l.produitId()).ifPresent(p -> {
                boolean rupture = p.getQuantite() <= 0;
                p.setQuantite(p.getQuantite() + l.quantite());
                if (rupture) p.setDisponibilite(true);
            });
        }
    }

    private void verifier(String recue) {
        if (!cle.equals(recue)) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
    }
}
