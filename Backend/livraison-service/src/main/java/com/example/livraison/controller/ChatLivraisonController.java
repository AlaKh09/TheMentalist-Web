package com.example.livraison.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.constraints.Positive;
import com.example.livraison.client.CommandeClient;
import com.example.livraison.client.UserClient;
import com.example.livraison.entity.*;
import com.example.livraison.repository.*;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.http.HttpHeaders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.*;

import static org.springframework.http.HttpStatus.*;

@RestController
@RequestMapping("/api/livraisons/commande/{commandeId}/messages")
public class ChatLivraisonController {
    private final LivraisonRepository livraisons;
    private final MessageLivraisonRepository messages;
    private final UserClient users;
    private final CommandeClient commandes;
    private final EntityManager em;

    public ChatLivraisonController(LivraisonRepository livraisons, MessageLivraisonRepository messages,
                                    UserClient users, CommandeClient commandes, EntityManager em) {
        this.livraisons = livraisons;
        this.messages = messages;
        this.users = users;
        this.commandes = commandes;
        this.em = em;
    }

    public record Envoi(@io.swagger.v3.oas.annotations.media.Schema(example = "Je suis devant la porte 2") @jakarta.validation.constraints.NotBlank @jakarta.validation.constraints.Size(max = 1000) String texte) {}
    public record Message(Long id, String texte, Instant dateEnvoi, boolean moi) {}
    public record Discussion(boolean ouverte, List<Message> messages) {}

    @Operation(summary = "Lire les messages de la commande", description = "Accès — CLIENT ou LIVREUR de la commande. Réponse vide avant affectation.")
    @ApiResponse(responseCode = "200", description = "Requête réussie", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "404", description = "Ressource introuvable")
    @GetMapping
    @Transactional(readOnly = true)
    public Discussion lire(@PathVariable("commandeId") @Positive Long id, @Parameter(hidden = true) @RequestHeader(HttpHeaders.AUTHORIZATION) String auth) {
        return discussion(id, auth, null);
    }

    @Operation(summary = "Envoyer un message pendant la livraison", description = "Accès — CLIENT ou LIVREUR de la commande")
    @ApiResponse(responseCode = "201", description = "Création réussie", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "404", description = "Ressource introuvable")
    @ApiResponse(responseCode = "409", description = "Conflit avec une fiche existante ou un état métier incompatible")
    @PostMapping
    @ResponseStatus(CREATED)
    @Transactional
    public Discussion envoyer(@PathVariable("commandeId") @Positive Long id, @Parameter(hidden = true) @RequestHeader(HttpHeaders.AUTHORIZATION) String auth,
                               @RequestBody @jakarta.validation.Valid Envoi envoi) {
        if (envoi.texte() == null || envoi.texte().isBlank() || envoi.texte().length() > 1000) {
            throw new ResponseStatusException(BAD_REQUEST);
        }
        return discussion(id, auth, envoi.texte().strip());
    }

    private Discussion discussion(Long id, String auth, String texte) {
        var user = users.getCurrentUser(auth);
        var livraison = livraisons.findByCommandeId(id).orElse(null);
        if (livraison == null || livraison.getLivreur() == null) {
            if (texte == null) return null;
            throw new ResponseStatusException(CONFLICT);
        }
        var commande = commandes.getDetails(id, auth);
        if (texte != null) em.refresh(livraison, LockModeType.PESSIMISTIC_WRITE);
        Long conducteur = livraison.getLivreur().getClientid();
        if (conducteur == null || !(commande.get("clientId") instanceof Number client)) {
            throw new ResponseStatusException(FORBIDDEN);
        }
        Long clientId = client.longValue();
        Long moi = user.iduser();
        if (!clientId.equals(moi) && !conducteur.equals(moi)) throw new ResponseStatusException(FORBIDDEN);

        boolean ouverte = (livraison.getStatut() == StatutLivraison.ASSIGNEE
                || livraison.getStatut() == StatutLivraison.EN_COURS)
                && !"ANNULEE".equals(commande.get("statut")) && !"LIVREE".equals(commande.get("statut"));
        if (texte != null) {
            if (!ouverte) throw new ResponseStatusException(CONFLICT);
            messages.save(new MessageLivraison(livraison.getId(), clientId, conducteur, moi, texte));
        }
        var recents = messages.findTop100ByLivraisonIdAndClientIdAndUtilisateurLivreurIdOrderByIdDesc(
                livraison.getId(), clientId, conducteur);
        Collections.reverse(recents);
        return new Discussion(ouverte, recents.stream().map(m ->
                new Message(m.getId(), m.getTexte(), m.getDateEnvoi(), moi.equals(m.getAuteurId()))).toList());
    }
}
