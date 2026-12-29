package com.thementalist.commande.service;

import com.thementalist.commande.client.UtilisateurClient;
import com.thementalist.commande.client.UtilisateurDto;
import com.thementalist.commande.dto.CommandeRequest;
import com.thementalist.commande.dto.CommandeResponse;
import com.thementalist.commande.dto.LigneRequest;
import com.thementalist.commande.entity.Commande;
import com.thementalist.commande.entity.ModePaiement;
import com.thementalist.commande.entity.StatutCommande;
import com.thementalist.commande.exception.CommandeInvalideException;
import com.thementalist.commande.exception.RessourceIntrouvableException;
import com.thementalist.commande.exception.ServiceIndisponibleException;
import com.thementalist.commande.exception.TransitionInvalideException;
import com.thementalist.commande.messaging.CommandeEventPublisher;
import com.thementalist.commande.repository.AnnulationCommandeRepository;
import com.thementalist.commande.repository.CommandeRepository;
import feign.FeignException;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Service
@Transactional
public class CommandeService {
    private final CommandeRepository commandeRepository;
    private final AnnulationCommandeRepository annulationRepository;
    private final UtilisateurClient utilisateurClient;
    private final ProduitVerifier produitVerifier;
    /** Absent si foodexpress.rabbitmq.enabled=false. */
    private final ObjectProvider<CommandeEventPublisher> eventPublisher;
    private final boolean verifierClient;
    private final AccesCommandeService accesCommandeService;

    public CommandeService(
            CommandeRepository commandeRepository,
            AnnulationCommandeRepository annulationRepository,
            UtilisateurClient utilisateurClient,
            ProduitVerifier produitVerifier,
            ObjectProvider<CommandeEventPublisher> eventPublisher,
            @Value("${foodexpress.verifier-client:false}") boolean verifierClient,
            AccesCommandeService accesCommandeService
    ) {
        this.commandeRepository = commandeRepository;
        this.annulationRepository = annulationRepository;
        this.utilisateurClient = utilisateurClient;
        this.produitVerifier = produitVerifier;
        this.eventPublisher = eventPublisher;
        this.verifierClient = verifierClient;
        this.accesCommandeService = accesCommandeService;
    }

    public CommandeResponse creer(CommandeRequest request) {
        // CLIENT : le clientId du body est ignoré, remplacé par celui du token
        Long clientId = accesCommandeService.clientIdPourCreation(request.clientId());
        if (verifierClient) {
            UtilisateurDto utilisateur;
            try {
                utilisateur = utilisateurClient.trouverUtilisateur(clientId);
            } catch (FeignException.NotFound exception) {
                throw new CommandeInvalideException("Client introuvable");
            } catch (FeignException exception) {
                throw new ServiceIndisponibleException("Le service utilisateur est indisponible");
            }
            if (utilisateur != null && "BLOQUE".equalsIgnoreCase(utilisateur.statut())) {
                throw new CommandeInvalideException("Client bloqué");
            }
        }

        Commande commande = new Commande();
        commande.setClientId(clientId);
        commande.setRestaurantId(request.restaurantId());
        commande.setAdresseLivraison(request.adresseLivraison());
        var lieu = produitVerifier.lieuRetrait(request.restaurantId());
        commande.setLatitudeRestaurant(lieu.latitude());
        commande.setLongitudeRestaurant(lieu.longitude());
        commande.setLatitudeLivraison(request.latitudeLivraison());
        commande.setLongitudeLivraison(request.longitudeLivraison());
        commande.setModePaiement(request.modePaiement());
        commande.setStatut(StatutCommande.CREEE);
        commande.setDateCreation(LocalDateTime.now());

        for (LigneRequest ligneRequest : request.lignes()) {
            commande.ajouterLigne(produitVerifier.construireLigne(request.restaurantId(), ligneRequest));
        }
        commande.recalculerMontantTotal();

        if (commande.getModePaiement() == ModePaiement.ESPECES) {
            commande.setStatut(StatutCommande.CONFIRMEE);
        }
        var lignes = java.util.List.copyOf(commande.getLignes());
        produitVerifier.reserverStock(lignes);
        // si l'enregistrement échoue, le stock réservé est rendu
        org.springframework.transaction.support.TransactionSynchronizationManager.registerSynchronization(
                new org.springframework.transaction.support.TransactionSynchronization() {
                    @Override
                    public void afterCompletion(int status) {
                        if (status != STATUS_COMMITTED) produitVerifier.libererStock(lignes);
                    }
                });
        Commande enregistree = commandeRepository.save(commande);
        if (portefeuilleClient != null) portefeuilleClient.appliquer(enregistree);

        // Envoyés après le commit de la transaction
        eventPublisher.ifAvailable(publisher -> {
            publisher.publierCreee(enregistree);
            if (enregistree.getStatut() == StatutCommande.CONFIRMEE) {
                publisher.publierConfirmee(enregistree);
            }
        });
        return CommandeResponse.from(enregistree);
    }

    @Transactional(readOnly = true)
    public CommandeResponse trouver(Long id) {
        return CommandeResponse.from(trouverEntiteAutorisee(id));
    }

    @Transactional(readOnly = true)
    public List<CommandeResponse> lister(Long clientIdDemande, Long restaurantId) {
        // CLIENT : uniquement ses commandes
        Long clientId = accesCommandeService.clientIdPourListe(clientIdDemande);
        List<Commande> commandes;
        if (clientId != null) {
            commandes = commandeRepository.findByClientIdOrderByDateCreationDesc(clientId);
        } else if (restaurantId != null) {
            commandes = commandeRepository.findByRestaurantIdOrderByDateCreationDesc(restaurantId);
        } else {
            commandes = commandeRepository.findAll();
        }

        // RESTAURATEUR : uniquement les commandes de ses restaurants
        Set<Long> restaurantsAutorises = accesCommandeService.restaurantsAutorises();
        return commandes.stream()
                .filter(commande -> restaurantId == null || restaurantId.equals(commande.getRestaurantId()))
                .filter(commande -> restaurantsAutorises == null
                        || restaurantsAutorises.contains(commande.getRestaurantId()))
                .map(CommandeResponse::from)
                .toList();
    }

    public CommandeResponse changerStatut(Long id, StatutCommande nouveauStatut) {
        // RESTAURATEUR : 403 si la commande n'est pas d'un de ses restaurants
        Commande commande = trouverEntiteAutorisee(id);
        if (nouveauStatut == StatutCommande.ANNULEE
                || !commande.getStatut().peutPasserA(nouveauStatut)) {
            throw new TransitionInvalideException(
                    "Transition impossible de " + commande.getStatut() + " vers " + nouveauStatut
            );
        }
        commande.setStatut(nouveauStatut);
        if (nouveauStatut == StatutCommande.LIVREE) {
            commande.setDateLivraison(LocalDateTime.now());
        }
        Commande enregistree = commandeRepository.save(commande);
        if (nouveauStatut == StatutCommande.CONFIRMEE) {
            eventPublisher.ifAvailable(publisher -> publisher.publierConfirmee(enregistree));
        }
        return CommandeResponse.from(enregistree);
    }

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private PortefeuilleClientService portefeuilleClient;

    public void supprimer(Long id) {
        Commande commande = trouverEntite(id);
        if (commande.getStatut() == StatutCommande.CREEE || commande.getStatut() == StatutCommande.CONFIRMEE) {
            produitVerifier.libererStock(commande.getLignes());
        }
        annulationRepository.deleteByCommande_Id(id);
        commandeRepository.delete(commande);
    }

    /**
     * Commande de la requête HTTP en cours : 403 si un CLIENT n'en est pas le propriétaire.
     * Utilisé par les opérations REST (lecture, lignes, annulation), jamais par les listeners.
     */
    @Transactional(readOnly = true)
    public Commande trouverEntiteAutorisee(Long id) {
        Commande commande = trouverEntite(id);
        accesCommandeService.verifierProprietaire(commande);
        return commande;
    }

    /** Sans contrôle d'accès : statut, suppression, listeners RabbitMQ. */
    @Transactional(readOnly = true)
    public Commande trouverEntite(Long id) {
        return commandeRepository.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Commande introuvable: " + id));
    }
}
