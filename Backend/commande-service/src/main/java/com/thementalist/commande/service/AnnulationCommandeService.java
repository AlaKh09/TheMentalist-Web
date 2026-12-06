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

@Service
@Transactional
public class AnnulationCommandeService {
    private final CommandeService commandeService;
    private final CommandeRepository commandeRepository;
    private final AnnulationCommandeRepository annulationRepository;
    /** Absent si foodexpress.rabbitmq.enabled=false. */
    private final ObjectProvider<CommandeEventPublisher> eventPublisher;

    public AnnulationCommandeService(
            CommandeService commandeService,
            CommandeRepository commandeRepository,
            AnnulationCommandeRepository annulationRepository,
            ObjectProvider<CommandeEventPublisher> eventPublisher
    ) {
        this.commandeService = commandeService;
        this.commandeRepository = commandeRepository;
        this.annulationRepository = annulationRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional(readOnly = true)
    public List<AnnulationResponse> lister() {
        return annulationRepository.findAll().stream()
                .map(AnnulationResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public AnnulationResponse trouver(Long commandeId) {
        commandeService.trouverEntite(commandeId);
        return AnnulationResponse.from(trouverAnnulation(commandeId));
    }

    public CommandeResponse annuler(Long commandeId, String motif) {
        Commande commande = commandeService.trouverEntite(commandeId);
        if (commande.getStatut() != StatutCommande.CREEE
                && commande.getStatut() != StatutCommande.CONFIRMEE) {
            throw new TransitionInvalideException(
                    "Une commande ne peut être annulée que si elle est créée ou confirmée"
            );
        }
        annulationRepository.save(new AnnulationCommande(commande, motif));
        commande.setStatut(StatutCommande.ANNULEE);
        Commande enregistree = commandeRepository.save(commande);
        eventPublisher.ifAvailable(publisher -> publisher.publierAnnulee(enregistree, motif));
        return CommandeResponse.from(enregistree);
    }

    public AnnulationResponse modifierMotif(Long commandeId, String motif) {
        commandeService.trouverEntite(commandeId);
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
