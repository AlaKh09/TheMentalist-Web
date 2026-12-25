
package com.example.livraison.service;

import com.example.livraison.client.CommandeClient;
import com.example.livraison.client.UserClient;
import com.example.livraison.config.LivraisonRabbitConfig.LivraisonEvent;
import com.example.livraison.config.LivraisonRabbitConfig.LivraisonNotification;
import com.example.livraison.dto.UserResponse;
import com.example.livraison.entity.Livreur;
import com.example.livraison.entity.Livraison;
import com.example.livraison.entity.StatutLivraison;
import com.example.livraison.repository.LivreurRepository;
import com.example.livraison.repository.LivraisonRepository;

import feign.FeignException;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class LivraisonService {

    private final LivraisonRepository livraisonRepository;
    private final LivreurRepository livreurRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final CommandeClient commandeClient;
    private final UserClient userClient;

    public LivraisonService(
            LivraisonRepository livraisonRepository,
            LivreurRepository livreurRepository,
            ApplicationEventPublisher eventPublisher,
            CommandeClient commandeClient,
            UserClient userClient) {

        this.livraisonRepository = livraisonRepository;
        this.livreurRepository = livreurRepository;
        this.eventPublisher = eventPublisher;
        this.commandeClient = commandeClient;
        this.userClient = userClient;
    }

    // GET ALL
    public List<Livraison> getAllLivraisons() {
        return livraisonRepository.findAll();
    }

    // GET BY ID
    public Livraison getLivraisonById(Long id, String authorization) {

        Livraison livraison = livraisonRepository.findById(id)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Delivery not found: " + id
                        ));

        verifierProprietaire(livraison, authorization);

        return livraison;
    }

    // CREATE DELIVERY
    @Transactional
    public Livraison creerLivraison(Long commandeId, String authorization) {

        if (livraisonRepository.existsByCommandeId(commandeId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A delivery already exists for commande: " + commandeId
            );
        }

        verifierCommande(commandeId, authorization);

        Livreur livreur = livreurRepository
                .findFirstByDisponibleTrueOrderByIdAsc()
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.CONFLICT,
                                "No delivery driver is available"
                        ));

        Livraison livraison = new Livraison();

        livraison.setCommandeId(commandeId);
        livraison.setLivreur(livreur);
        livraison.setStatut(StatutLivraison.ASSIGNEE);
        livraison.setDateAffectation(LocalDateTime.now());

        livreur.setDisponible(false);

        livreurRepository.save(livreur);

        Livraison saved = livraisonRepository.save(livraison);

        publishNotification("livraison.assignee", saved);

        return saved;
    }

    // START DELIVERY
    @Transactional
    public Livraison demarrerLivraison(Long id, String authorization) {

        Livraison livraison = getLivraisonById(id, authorization);

        if (livraison.getStatut() != StatutLivraison.ASSIGNEE) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only assigned deliveries can be started. Current status: "
                            + livraison.getStatut()
            );
        }

        livraison.setStatut(StatutLivraison.EN_COURS);

        Livraison saved = livraisonRepository.save(livraison);

        publishNotification("livraison.demarree", saved);

        return saved;
    }

    // COMPLETE DELIVERY
    @Transactional
    public Livraison terminerLivraison(Long id, String authorization) {

        Livraison livraison = getLivraisonById(id, authorization);

        if (livraison.getStatut() != StatutLivraison.EN_COURS) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only deliveries in progress can be completed. Current status: "
                            + livraison.getStatut()
            );
        }

        livraison.setStatut(StatutLivraison.LIVREE);
        livraison.setDateLivraison(LocalDateTime.now());

        Livreur livreur = livraison.getLivreur();
        livreur.setDisponible(true);

        livreurRepository.save(livreur);

        Livraison saved = livraisonRepository.save(livraison);

        publishNotification("livraison.terminee", saved);

        return saved;
    }

    // VERIFY DELIVERY OWNER
    private void verifierProprietaire(
            Livraison livraison,
            String authorization) {

        UserResponse utilisateur = getCurrentUser(authorization);

        // ADMIN peut accéder à toutes les livraisons.
        if ("ADMIN".equals(utilisateur.role())) {
            return;
        }

        // Seul un LIVREUR peut accéder aux livraisons via ces opérations.
        if (!"LIVREUR".equals(utilisateur.role())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only ADMIN or LIVREUR can access this delivery"
            );
        }

        // Vérifier que le livreur connecté est celui affecté.
        if (livraison.getLivreur() == null
                || livraison.getLivreur().getClientid() == null
                || !utilisateur.iduser().equals(
                livraison.getLivreur().getClientid())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not the owner of this delivery"
            );
        }
    }

    // GET CURRENT USER FROM USER SERVICE
    private UserResponse getCurrentUser(String authorization) {

        if (authorization == null || authorization.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "A bearer token is required"
            );
        }

        try {
            return userClient.getCurrentUser(authorization);

        } catch (FeignException exception) {

            throw switch (exception.status()) {
                case 401 -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "User Service rejected the credentials"
                );

                case 403 -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "User Service denied access"
                );

                case 404 -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Current user not found"
                );

                default -> new ResponseStatusException(
                        HttpStatus.SERVICE_UNAVAILABLE,
                        "User Service is unavailable. Try again later."
                );
            };
        }
    }

    // VERIFY ORDER
    private void verifierCommande(Long commandeId, String authorization) {

        if (authorization == null || authorization.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "A bearer token is required to verify the order"
            );
        }

        try {
            commandeClient.getCommande(commandeId, authorization);

        } catch (FeignException exception) {

            throw switch (exception.status()) {
                case 404 -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Order not found: " + commandeId
                );

                case 401 -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Commande rejected the credentials"
                );

                case 403 -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Commande denied access to the order"
                );

                default -> new ResponseStatusException(
                        HttpStatus.SERVICE_UNAVAILABLE,
                        "Commande is unavailable. Try again later."
                );
            };
        }
    }

    // PUBLISH NOTIFICATION
    private void publishNotification(String routingKey, Livraison livraison) {

        var event = new LivraisonEvent(
                livraison.getId(),
                livraison.getCommandeId(),
                livraison.getLivreur().getId(),
                livraison.getStatut().name()
        );

        eventPublisher.publishEvent(
                new LivraisonNotification(routingKey, event)
        );
    }
}
