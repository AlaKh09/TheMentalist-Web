package com.example.livraison.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.constraints.Positive;
import com.example.livraison.client.InterneClients;
import com.example.livraison.client.UserClient;
import com.example.livraison.config.SuiviSocket;
import com.example.livraison.entity.*;
import com.example.livraison.repository.LivraisonRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpHeaders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.List;
import static org.springframework.http.HttpStatus.*;

@RestController
@RequestMapping("/api/livraisons/commande/{id}/position")
public class PositionController {
    public record Point(@NotNull @DecimalMin("-85") @DecimalMax("85") @io.swagger.v3.oas.annotations.media.Schema(example = "36.8065") Double lat,
                        @NotNull @DecimalMin("-180") @DecimalMax("180") @io.swagger.v3.oas.annotations.media.Schema(example = "10.1815") Double lng) {}
    public record Trajet(@NotNull @Valid Point coursier,
                         boolean simulation, @NotNull @Size(max=1500) List<@NotNull @Valid Point> route,
                         @PositiveOrZero Integer secondes) {}
    public record Releve(Long conducteur, Instant date, Trajet trajet) {}
    public record Etat(String canal, boolean actif, Releve releve, Point restaurant, Point destination) {}

    private final LivraisonRepository livraisons;
    private final UserClient users;
    private final InterneClients commandes;
    private final EntityManager em;
    private final SuiviSocket socket;
    private final ApplicationEventPublisher events;
    private final JsonMapper json = JsonMapper.builder().build();

    public PositionController(LivraisonRepository livraisons, UserClient users, InterneClients commandes,
                              EntityManager em, SuiviSocket socket, ApplicationEventPublisher events) {
        this.livraisons = livraisons;
        this.users = users;
        this.commandes = commandes;
        this.em = em;
        this.socket = socket;
        this.events = events;
    }

    @Operation(summary = "Consulter la position et le trajet", description = "Accès — CLIENT ou LIVREUR de la commande")
    @ApiResponse(responseCode = "200", description = "Requête réussie", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "404", description = "Ressource introuvable")
    @GetMapping
    @Transactional(readOnly = true)
    public Etat lire(@PathVariable("id") @Positive Long id, @Parameter(hidden = true) @RequestHeader(HttpHeaders.AUTHORIZATION) String auth) {
        return acces(id, auth, false, null);
    }

    @Operation(summary = "Partager la position du livreur", description = "Accès — LIVREUR affecté")
    @ApiResponse(responseCode = "200", description = "Requête réussie", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "404", description = "Ressource introuvable")
    @ApiResponse(responseCode = "409", description = "Conflit avec une fiche existante ou un état métier incompatible")
    @PutMapping
    @Transactional
    public Etat partager(@PathVariable("id") @Positive Long id, @Parameter(hidden = true) @RequestHeader(HttpHeaders.AUTHORIZATION) String auth,
                         @RequestBody @Valid Trajet trajet) {
        return acces(id, auth, true, trajet);
    }

    @Operation(summary = "Arrêter le partage de position", description = "Accès — LIVREUR affecté")
    @ApiResponse(responseCode = "200", description = "Requête réussie", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "404", description = "Ressource introuvable")
    @ApiResponse(responseCode = "409", description = "Conflit avec une fiche existante ou un état métier incompatible")
    @DeleteMapping
    @Transactional
    public Etat arreter(@PathVariable("id") @Positive Long id, @Parameter(hidden = true) @RequestHeader(HttpHeaders.AUTHORIZATION) String auth) {
        return acces(id, auth, true, null);
    }

    private Etat acces(Long id, String auth, boolean modifier, Trajet trajet) {
        var user = users.getCurrentUser(auth);
        var livraison = livraisons.findByCommandeId(id).orElse(null);
        if (livraison == null) {
            if (modifier) throw new ResponseStatusException(CONFLICT);
            return new Etat(null, false, null, null, null);
        }
        if (modifier) em.refresh(livraison, LockModeType.PESSIMISTIC_WRITE);
        Long conducteur = livraison.getLivreur() == null ? null : livraison.getLivreur().getClientid();
        boolean livreur = conducteur != null && conducteur.equals(user.iduser()) && "LIVREUR".equals(user.role());
        if (!livreur && (modifier || !"CLIENT".equals(user.role()))) throw new ResponseStatusException(FORBIDDEN);
        // Les repères viennent exclusivement de la commande, jamais du téléphone du livreur.
        Point restaurant = null;
        Point destination = null;
        if (!modifier) {
            var lieux = commandes.trajet(id);
            if (!livreur && !user.iduser().equals(lieux.clientId())) throw new ResponseStatusException(FORBIDDEN);
            if (lieux.latitudeRestaurant() != null && lieux.longitudeRestaurant() != null)
                restaurant = new Point(lieux.latitudeRestaurant(), lieux.longitudeRestaurant());
            if (lieux.latitudeLivraison() != null && lieux.longitudeLivraison() != null)
                destination = new Point(lieux.latitudeLivraison(), lieux.longitudeLivraison());
        }
        if (livraison.getStatut() != StatutLivraison.EN_COURS) {
            if (modifier && trajet != null) throw new ResponseStatusException(CONFLICT);
            return new Etat(null, false, null, null, null);
        }
        Releve releve = null;
        if (modifier) {
            if (trajet != null) releve = new Releve(conducteur, Instant.now(), trajet);
            livraison.enregistrerSuivi(releve == null ? null : json.writeValueAsString(releve));
            events.publishEvent(new SuiviSocket.Changement(id, false));
        } else if (livraison.lireSuivi() != null) {
            var dernier = json.readValue(livraison.lireSuivi(), Releve.class);
            if (dernier.conducteur().equals(conducteur) && dernier.date().isAfter(Instant.now().minusSeconds(60)))
                releve = dernier;
        }
        return new Etat(socket.canal(id), true, releve, restaurant, destination);
    }
}
