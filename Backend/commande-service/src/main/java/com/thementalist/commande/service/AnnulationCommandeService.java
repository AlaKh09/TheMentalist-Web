package com.thementalist.commande.service;

import com.thementalist.commande.dto.AnnulationResponse;
import com.thementalist.commande.dto.CommandeResponse;
import com.thementalist.commande.entity.AnnulationCommande;
import com.thementalist.commande.entity.Commande;
import com.thementalist.commande.entity.StatutCommande;
import com.thementalist.commande.exception.RessourceIntrouvableException;
import com.thementalist.commande.exception.TransitionInvalideException;
import com.thementalist.commande.messaging.CommandeEventPublisher;
import com.thementalist.commande.repository.AnnulationCommandeRepository;
import com.thementalist.commande.repository.CommandeRepository;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
@Transactional
public class AnnulationCommandeService {
    private final CommandeService commandeService;
    private final CommandeRepository commandeRepository;
    private final AnnulationCommandeRepository annulationRepository;
    /** Absent si foodexpress.rabbitmq.enabled=false. */
    private final ObjectProvider<CommandeEventPublisher> eventPublisher;
    private final AccesCommandeService accesCommandeService;
    @org.springframework.beans.factory.annotation.Autowired
    private ProduitVerifier produitVerifier;
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private com.thementalist.commande.client.LivraisonInterneClient livraisons;
    @org.springframework.beans.factory.annotation.Value("${foodexpress.cle-interne:fx-interne-dev}")
    private String cle;

    public AnnulationCommandeService(
            CommandeService commandeService,
            CommandeRepository commandeRepository,
            AnnulationCommandeRepository annulationRepository,
            ObjectProvider<CommandeEventPublisher> eventPublisher,
            AccesCommandeService accesCommandeService
    ) {
        this.commandeService = commandeService;
        this.commandeRepository = commandeRepository;
        this.annulationRepository = annulationRepository;
        this.eventPublisher = eventPublisher;
        this.accesCommandeService = accesCommandeService;
    }

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private UtilisateurCourant utilisateurCourant;

    /** Un livreur ne peut annuler que la commande qui lui est assignée. */
    private void verifierLivreurAssigne(Long commandeId) {
        var auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) return; // annulation déclenchée par un événement interne
        var roles = auth.getAuthorities().stream().map(a -> a.getAuthority()).toList();
        if (!roles.contains("ROLE_LIVREUR") || roles.contains("ROLE_ADMIN") || roles.contains("ROLE_RESTAURATEUR")) return;
        Object livreur = livraisons.livreur(commandeId, cle).get("userId");
        if (!(livreur instanceof Number n) || n.longValue() != utilisateurCourant.idClientConnecte()) {
            throw new com.thementalist.commande.exception.AccesInterditException("Cette commande ne vous est pas assignée");
        }
    }

    @Transactional(readOnly = true)
    public List<AnnulationResponse> lister() {
        if (accesCommandeService.controleClient()) {
            // CLIENT : uniquement les annulations de ses commandes
            Long clientId = accesCommandeService.clientIdPourListe(null);
            return annulationRepository.findAll().stream()
                    .filter(annulation -> clientId.equals(annulation.getCommande().getClientId()))
                    .map(AnnulationResponse::from)
                    .toList();
        }
        Set<Long> restaurantsAutorises = accesCommandeService.restaurantsAutorises();
        if (restaurantsAutorises != null) {
            // RESTAURATEUR : uniquement les annulations des commandes de ses restaurants
            return annulationRepository.findAll().stream()
                    .filter(annulation -> restaurantsAutorises.contains(annulation.getCommande().getRestaurantId()))
                    .map(AnnulationResponse::from)
                    .toList();
        }
        // ADMIN, LIVREUR : tout
        return annulationRepository.findAll().stream()
                .map(AnnulationResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public AnnulationResponse trouver(Long commandeId) {
        commandeService.trouverEntiteAutorisee(commandeId);
        return AnnulationResponse.from(trouverAnnulation(commandeId));
    }

    /** Appelé en REST et par PaiementListener (sans utilisateur connecté : aucun contrôle). */
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private PortefeuilleClientService portefeuilleClient;

    public CommandeResponse annuler(Long commandeId, String motif) {
        Commande commande = commandeService.trouverEntiteAutorisee(commandeId);
        if (commande.getStatut() == StatutCommande.LIVREE
                || commande.getStatut() == StatutCommande.ANNULEE) {
            throw new TransitionInvalideException(
                    "Une commande livrée ou déjà annulée ne peut pas être annulée"
            );
        }
        verifierLivreurAssigne(commandeId);
        annulationRepository.save(new AnnulationCommande(commande, motif));
        if (livraisons != null) {
            // libère le livreur ; si le service est indisponible, la livraison sera abandonnée plus tard
            try {
                livraisons.abandonner(commandeId, cle);
            } catch (Exception e) {
                org.slf4j.LoggerFactory.getLogger(getClass()).warn("Livreur non libéré : {}", e.getMessage());
            }
        }
        commande.setStatut(StatutCommande.ANNULEE);
        produitVerifier.libererStock(commande.getLignes());
        if (portefeuilleClient != null) portefeuilleClient.rendre(commandeId);
        Commande enregistree = commandeRepository.save(commande);
        eventPublisher.ifAvailable(publisher -> publisher.publierAnnulee(enregistree, motif));
        return CommandeResponse.from(enregistree);
    }

    public AnnulationResponse modifierMotif(Long commandeId, String motif) {
        commandeService.trouverEntiteAutorisee(commandeId);
        AnnulationCommande annulation = trouverAnnulation(commandeId);
        annulation.setMotif(motif);
        return AnnulationResponse.from(annulationRepository.save(annulation));
    }

    private AnnulationCommande trouverAnnulation(Long commandeId) {
        return annulationRepository.findByCommande_Id(commandeId)
                .orElseThrow(() -> new RessourceIntrouvableException(
                        "Aucune annulation pour la commande: " + commandeId
                ));
    }
}
