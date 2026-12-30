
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
    private com.example.livraison.client.InterneClients internes;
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

    public Livraison getForRestaurant(Long id, Long restaurantId, String authorization) {
        Livraison livraison = findDelivery(id);
        // Commande vérifie le propriétaire du restaurant avec le JWT de l'appelant.
        var commande = commandeClient.getDetails(livraison.getCommandeId(), authorization);
        if (commande == null || !(commande.get("restaurantId") instanceof Number actual)
                || actual.longValue() != restaurantId.longValue()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Livraison introuvable pour ce restaurant");
        }
        return livraison;
    }

    // GET BY ID
    public Livraison getLivraisonById(Long id, String authorization) {

        Livraison livraison = findDelivery(id);
        verifierProprietaire(livraison, authorization);
        return livraison;
    }

    private Livraison findDelivery(Long id) {
        return livraisonRepository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Delivery not found: " + id));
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

        var commande = verifierCommande(commandeId, authorization);

        Livreur livreur = (livreurId == null
                ? livreurRepository.findFirstByDisponibleTrueOrderByIdAsc()
                        .filter(l -> nonBloque(l.getId(), authorization))
                        .or(() -> livreurRepository.findAll().stream()
                                .filter(l -> l.isDisponible() && nonBloque(l.getId(), authorization))
                                .min(java.util.Comparator.comparing(Livreur::getId)))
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

        publishNotification("livraison.assignee", saved, null, null, commande);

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

        var commande = commandeClient.getDetails(livraison.getCommandeId(), authorization);
        if ("ANNULEE".equals(commande.get("statut"))) {
            return abandonner(livraison);
        }
        livraison.setStatut(StatutLivraison.EN_COURS);

        Livraison saved = livraisonRepository.save(livraison);

        publishNotification("livraison.demarree", saved, null, null, commande);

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
        eventPublisher.publishEvent(new com.example.livraison.config.SuiviSocket.Changement(livraison.getCommandeId(), true));
        livraison.setDateLivraison(LocalDateTime.now());

        Livreur livreur = livraison.getLivreur();
        livreur.setDisponible(true);

        livreurRepository.save(livreur);

        Livraison saved = livraisonRepository.save(livraison);

        Double especes = "ESPECES".equals(commande.get("modePaiement"))
                && commande.get("montantTotal") instanceof Number montant ? montant.doubleValue() : null;
        publishNotification("livraison.terminee", saved, gain, especesAEncaisser(saved.getCommandeId(), especes), commande);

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
    private java.util.Map<String, Object> verifierCommande(Long commandeId, String authorization) {

        if (authorization == null || authorization.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "A bearer token is required to verify the order"
            );
        }

        try {
            return commandeClient.getDetails(commandeId, authorization);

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
        eventPublisher.publishEvent(new com.example.livraison.config.SuiviSocket.Changement(livraison.getCommandeId(), true));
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

    private boolean nonBloque(Long livreurId, String authorization) {
        try {
            verifierNonBloque(livreurId, authorization);
            return true;
        } catch (ResponseStatusException exception) {
            return false;
        }
    }

    /** Livreur disponible, non bloqué, avec le moins d'espèces. Sans effet si déjà assignée ou personne. */
    @Transactional
    public void assignerAutomatiquement(Long commandeId, String cle, java.util.Map<String, Object> commande) {
        if (portefeuilleClient == null || livraisonRepository.existsByCommandeId(commandeId)) return;
        java.util.Map<Long, java.util.Map<String, Object>> caisses = new java.util.HashMap<>();
        portefeuilleClient.caisses(cle).forEach(c -> caisses.put(((Number) c.get("livreurId")).longValue(), c));
        java.util.function.ToDoubleFunction<Livreur> especes = l -> caisses.containsKey(l.getId())
                ? ((Number) caisses.get(l.getId()).get("especes")).doubleValue() : 0.0;
        livreurRepository.findByDisponibleTrueAndClientidIsNotNullOrderByIdAsc().stream()
                .filter(l -> !caisses.containsKey(l.getId()) || !Boolean.TRUE.equals(caisses.get(l.getId()).get("bloque")))
                .min(java.util.Comparator.comparingDouble(especes).thenComparing(Livreur::getId))
                .ifPresent(livreur -> {
                    Livraison livraison = new Livraison();
                    livraison.setCommandeId(commandeId);
                    livraison.setLivreur(livreur);
                    livraison.setStatut(StatutLivraison.ASSIGNEE);
                    livraison.setDateAffectation(LocalDateTime.now());
                    livreur.setDisponible(false);
                    livreurRepository.save(livreur);
                    publishNotification("livraison.assignee", livraisonRepository.save(livraison), null, null, commande);
                });
    }

    @Transactional
    public void abandonnerPourCommande(Long commandeId) {
        livraisonRepository.findAll().stream()
                .filter(l -> l.getCommandeId().equals(commandeId)
                        && (l.getStatut() == StatutLivraison.ASSIGNEE || l.getStatut() == StatutLivraison.EN_COURS))
                .forEach(this::abandonner);
    }

    @Transactional
    public Long utilisateurLivreur(Long commandeId) {
        return livraisonRepository.findAll().stream()
                .filter(l -> l.getCommandeId().equals(commandeId) && l.getStatut() != StatutLivraison.ANNULEE)
                .map(l -> l.getLivreur().getClientid())
                .findFirst().orElse(null);
    }

    /** Montant réellement encaissé : total moins la compensation utilisée par le client. */
    private Double especesAEncaisser(Long commandeId, Double total) {
        if (total == null || internes == null) return total;
        Object reduction = internes.commande(commandeId).get("reduction");
        return reduction instanceof Number r ? Math.max(0, total - r.doubleValue()) : total;
    }

    // PUBLISH NOTIFICATION
    private void publishNotification(String routingKey, Livraison livraison, Double frais, Double especes,
                                     java.util.Map<String, Object> commande) {

        var event = new LivraisonEvent(
                livraison.getId(),
                livraison.getCommandeId(),
                livraison.getLivreur().getId(),
                livraison.getStatut().name(),
                frais,
                especes,
                commande.get("clientId") instanceof Number id ? id.longValue() : null,
                livraison.getLivreur().getClientid()
        );

        eventPublisher.publishEvent(
                new LivraisonNotification(routingKey, event)
        );
    }
}
