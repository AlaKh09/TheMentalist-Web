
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
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private com.example.livraison.client.PortefeuilleClient portefeuilleClient;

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

    public List<Livraison> getLivraisonsVisibles(String authorization) {
        UserResponse moi = getCurrentUser(authorization);
        if ("ADMIN".equals(moi.role())) {
            return getAllLivraisons();
        }
        return getAllLivraisons().stream()
                .filter(l -> l.getLivreur() != null && moi.iduser().equals(l.getLivreur().getClientid()))
                .toList();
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

    // Affectation automatique (premier livreur disponible)
    @Transactional
    public Livraison creerLivraison(Long commandeId, String authorization) {
        return creerLivraison(commandeId, null, authorization);
    }

    // CREATE DELIVERY
    @Transactional
    public Livraison creerLivraison(Long commandeId, Long livreurId, String authorization) {

        if (livraisonRepository.existsByCommandeId(commandeId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A delivery already exists for commande: " + commandeId
            );
        }

        verifierCommande(commandeId, authorization);

        Livreur livreur = (livreurId == null
                ? livreurRepository.findFirstByDisponibleTrueOrderByIdAsc()
                : livreurRepository.findById(livreurId).filter(Livreur::isDisponible))
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.CONFLICT,
                                "No delivery driver is available"
                        ));

        verifierNonBloque(livreur.getId(), authorization);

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

        if ("ANNULEE".equals(commandeClient.getDetails(livraison.getCommandeId(), authorization).get("statut"))) {
            return abandonner(livraison);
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

        var commande = commandeClient.getDetails(livraison.getCommandeId(), authorization);
        if ("ANNULEE".equals(commande.get("statut"))) {
            return abandonner(livraison);
        }
        // le livreur gagne 5 % du total de la commande
        Double gain = commande.get("montantTotal") instanceof Number total
                ? Math.round(total.doubleValue() * 0.05 * 1000) / 1000.0
                : null;
        livraison.setStatut(StatutLivraison.LIVREE);
        livraison.setDateLivraison(LocalDateTime.now());

        Livreur livreur = livraison.getLivreur();
        livreur.setDisponible(true);

        livreurRepository.save(livreur);

        Livraison saved = livraisonRepository.save(livraison);

        Double especes = "ESPECES".equals(commande.get("modePaiement"))
                && commande.get("montantTotal") instanceof Number montant ? montant.doubleValue() : null;
        publishNotification("livraison.terminee", saved, gain, especes);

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

    /** Commande annulée : la livraison est annulée et le livreur libéré, sans gain. */
    private Livraison abandonner(Livraison livraison) {
        livraison.setStatut(StatutLivraison.ANNULEE);
        Livreur livreur = livraison.getLivreur();
        livreur.setDisponible(true);
        livreurRepository.save(livreur);
        return livraisonRepository.save(livraison);
    }

    /** 409 si le livreur détient 500 DT d'espèces ou plus. */
    public void verifierNonBloque(Long livreurId, String authorization) {
        if (portefeuilleClient == null) return;
        try {
            if (Boolean.TRUE.equals(portefeuilleClient.getPortefeuille(livreurId, authorization).get("bloque"))) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Livreur bloqué : espèces à verser à l'administrateur");
            }
        } catch (FeignException.NotFound exception) {
            // pas encore de portefeuille : rien à verser
        } catch (FeignException exception) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Service portefeuille indisponible");
        }
    }

    // PUBLISH NOTIFICATION
    private void publishNotification(String routingKey, Livraison livraison) {
        publishNotification(routingKey, livraison, null, null);
    }

    private void publishNotification(String routingKey, Livraison livraison, Double frais, Double especes) {

        var event = new LivraisonEvent(
                livraison.getId(),
                livraison.getCommandeId(),
                livraison.getLivreur().getId(),
                livraison.getStatut().name(),
                frais,
                especes
        );

        eventPublisher.publishEvent(
                new LivraisonNotification(routingKey, event)
        );
    }
}
