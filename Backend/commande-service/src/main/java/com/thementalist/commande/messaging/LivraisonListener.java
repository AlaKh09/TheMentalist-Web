package com.thementalist.commande.messaging;

import com.thementalist.commande.config.RabbitMQConfig;
import com.thementalist.commande.entity.StatutCommande;
import com.thementalist.commande.exception.RessourceIntrouvableException;
import com.thementalist.commande.exception.TransitionInvalideException;
import com.thementalist.commande.messaging.event.LivraisonEvent;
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
 * livraison.demarree : CONFIRMEE -> EN_LIVRAISON
 * livraison.terminee : EN_LIVRAISON (ou CONFIRMEE) -> LIVREE (+ dateLivraison)
 * Les règles de StatutCommande.peutPasserA sont appliquées par CommandeService.changerStatut.
 */
@Component
@ConditionalOnProperty(name = "foodexpress.rabbitmq.enabled", havingValue = "true")
public class LivraisonListener {
    private static final Logger log = LoggerFactory.getLogger(LivraisonListener.class);
    /** Publiée par Livraison, normale mais sans effet sur la commande. */
    private static final String RK_LIVRAISON_ASSIGNEE = "livraison.assignee";

    private final CommandeService commandeService;

    public LivraisonListener(CommandeService commandeService) {
        this.commandeService = commandeService;
    }

    @RabbitListener(queues = RabbitMQConfig.QUEUE_LIVRAISON)
    public void recevoir(@Payload LivraisonEvent event,
                         @Header(AmqpHeaders.RECEIVED_ROUTING_KEY) String routingKey) {
        log.info("Message reçu [{}] : {}", routingKey, event);
        if (event == null || event.commandeId() == null) {
            log.warn("Message [{}] ignoré : commandeId manquant", routingKey);
            return;
        }
        Long commandeId = event.commandeId();
        StatutCommande cible = switch (routingKey) {
            case RabbitMQConfig.RK_LIVRAISON_DEMARREE -> StatutCommande.EN_LIVRAISON;
            case RabbitMQConfig.RK_LIVRAISON_TERMINEE -> StatutCommande.LIVREE;
            default -> null;
        };
        if (cible == null) {
            if (RK_LIVRAISON_ASSIGNEE.equals(routingKey)) {
                log.info("Message [{}] ignoré (non concerné)", routingKey);
            } else {
                log.warn("Routing key inconnue [{}] : message ignoré", routingKey);
            }
            return;
        }
        try {
            commandeService.changerStatut(commandeId, cible);
            log.info("Commande {} passée à {} ({})", commandeId, cible, routingKey);
        } catch (RessourceIntrouvableException | TransitionInvalideException exception) {
            log.warn("Message [{}] ignoré pour la commande {} : {}", routingKey, commandeId, exception.getMessage());
        }
    }
}
