package com.thementalist.commande.messaging;

import com.thementalist.commande.config.RabbitMQConfig;
import com.thementalist.commande.entity.Commande;
import com.thementalist.commande.entity.StatutCommande;
import com.thementalist.commande.exception.RessourceIntrouvableException;
import com.thementalist.commande.exception.TransitionInvalideException;
import com.thementalist.commande.messaging.event.PaiementEvent;
import com.thementalist.commande.service.AnnulationCommandeService;
import com.thementalist.commande.service.CommandeService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

/**
 * paiement.accepte : CREEE -> CONFIRMEE (publie CommandeConfirmee)
 * Un refus de carte simulée autorise une nouvelle tentative sur la même commande.
 * Autre paiement.refuse  : CREEE/CONFIRMEE -> ANNULEE, motif "Paiement refusé" (publie CommandeAnnulee)
 * Commande introuvable ou transition interdite : WARN et message ignoré (pas de boucle).
 */
@Component
@ConditionalOnProperty(name = "foodexpress.rabbitmq.enabled", havingValue = "true")
public class PaiementListener {
    private static final Logger log = LoggerFactory.getLogger(PaiementListener.class);
    /** Publiée par Paiement, normale mais sans effet sur la commande. */
    private static final String RK_PAIEMENT_REMBOURSE = "paiement.rembourse";

    private final CommandeService commandeService;
    private final AnnulationCommandeService annulationService;

    public PaiementListener(CommandeService commandeService, AnnulationCommandeService annulationService) {
        this.commandeService = commandeService;
        this.annulationService = annulationService;
    }

    @RabbitListener(queues = RabbitMQConfig.QUEUE_PAIEMENT)
    public void recevoir(@Payload PaiementEvent event,
                         @Header(AmqpHeaders.RECEIVED_ROUTING_KEY) String routingKey) {
        log.info("Message reçu [{}] : {}", routingKey, event);
        if (event == null || event.commandeId() == null) {
            log.warn("Message [{}] ignoré : commandeId manquant", routingKey);
            return;
        }
        Long commandeId = event.commandeId();
        try {
            switch (routingKey) {
                case RabbitMQConfig.RK_PAIEMENT_ACCEPTE -> paiementAccepte(commandeId);
                case RabbitMQConfig.RK_PAIEMENT_REFUSE -> {
                    if ("SIMULATION_REESSAYABLE".equals(event.motif())) {
                        log.info("Nouvelle tentative de paiement possible pour la commande {}", commandeId);
                    } else {
                        paiementRefuse(commandeId);
                    }
                }
                case RK_PAIEMENT_REMBOURSE -> log.info("Message [{}] ignoré (non concerné)", routingKey);
                default -> log.warn("Routing key inconnue [{}] : message ignoré", routingKey);
            }
        } catch (RessourceIntrouvableException | TransitionInvalideException exception) {
            log.warn("Message [{}] ignoré pour la commande {} : {}", routingKey, commandeId, exception.getMessage());
        }
    }

    private void paiementAccepte(Long commandeId) {
        Commande commande = commandeService.trouverEntite(commandeId);
        if (commande.getStatut() != StatutCommande.CREEE) {
            log.warn("Paiement accepté ignoré : la commande {} est {} (attendu CREEE)",
                    commandeId, commande.getStatut());
            return;
        }
        // changerStatut publie CommandeConfirmee après le commit
        commandeService.changerStatut(commandeId, StatutCommande.CONFIRMEE);
        log.info("Commande {} confirmée suite au paiement accepté", commandeId);
    }

    private void paiementRefuse(Long commandeId) {
        // annuler vérifie CREEE/CONFIRMEE, crée l'AnnulationCommande et publie CommandeAnnulee
        annulationService.annuler(commandeId, "Paiement refusé");
        log.info("Commande {} annulée suite au paiement refusé", commandeId);
    }
}
