package com.thementalist.commande.controller;

import com.thementalist.commande.repository.CommandeRepository;
import com.thementalist.commande.service.PortefeuilleClientService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.Map;

@RestController
public class CommandeInterneController {
    private final CommandeRepository commandes;
    private final PortefeuilleClientService portefeuille;
    private final String cle;

    public CommandeInterneController(CommandeRepository commandes, PortefeuilleClientService portefeuille,
            @Value("${foodexpress.cle-interne:fx-interne-dev}") String cle) {
        this.commandes = commandes;
        this.portefeuille = portefeuille;
        this.cle = cle;
    }

    public record Trajet(Long clientId, Double latitudeRestaurant, Double longitudeRestaurant,
                         Double latitudeLivraison, Double longitudeLivraison) {}

    @GetMapping("/interne/commandes/{id}/trajet")
    public Trajet trajet(@PathVariable("id") Long id, @RequestHeader("X-Cle-Interne") String recue) {
        if (!cle.equals(recue)) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        var c = commandes.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        return new Trajet(c.getClientId(), c.getLatitudeRestaurant(), c.getLongitudeRestaurant(),
                c.getLatitudeLivraison(), c.getLongitudeLivraison());
    }

    @GetMapping("/interne/commandes/{id}")
    public Map<String, Object> commande(@PathVariable("id") Long id, @RequestHeader("X-Cle-Interne") String recue) {
        if (!cle.equals(recue)) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        var c = commandes.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        return Map.of("clientId", c.getClientId(), "statut", c.getStatut().name(), "reduction", portefeuille.reduction(id));
    }
}
