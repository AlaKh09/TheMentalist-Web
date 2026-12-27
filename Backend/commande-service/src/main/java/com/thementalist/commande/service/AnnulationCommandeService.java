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
    public CommandeResponse annuler(Long commandeId, String motif) {
        Commande commande = commandeService.trouverEntiteAutorisee(commandeId);
        if (commande.getStatut() != StatutCommande.CREEE
                && commande.getStatut() != StatutCommande.CONFIRMEE) {
            throw new TransitionInvalideException(
                    "Une commande ne peut être annulée que si elle est créée ou confirmée"
            );
        }
        annulationRepository.save(new AnnulationCommande(commande, motif));
        commande.setStatut(StatutCommande.ANNULEE);
        produitVerifier.libererStock(commande.getLignes());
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
