package com.thementalist.commande.messaging;

import com.thementalist.commande.config.RabbitMQConfig;
import com.thementalist.commande.entity.Commande;
import com.thementalist.commande.messaging.event.CommandeEvent;
import com.thementalist.commande.messaging.event.LigneEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDateTime;

/**
 * Publie les événements de Commande sur l'exchange foodexpress.events.
 * L'événement est construit tout de suite (la session JPA est encore ouverte)
 * mais envoyé seulement après le commit de la transaction.
 * Si RabbitMQ est indisponible : WARN dans les logs, la requête HTTP ne échoue pas.
 */
@Component
@ConditionalOnProperty(name = "foodexpress.rabbitmq.enabled", havingValue = "true")
public class CommandeEventPublisher {
    private static final Logger log = LoggerFactory.getLogger(CommandeEventPublisher.class);

    private final RabbitTemplate rabbitTemplate;

    public CommandeEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publierCreee(Commande commande) {
        publier(RabbitMQConfig.RK_COMMANDE_CREEE, creerEvent("CommandeCreee", commande, null));
    }

    public void publierConfirmee(Commande commande) {
        publier(RabbitMQConfig.RK_COMMANDE_CONFIRMEE, creerEvent("CommandeConfirmee", commande, null));
    }

    public void publierAnnulee(Commande commande, String motif) {
        publier(RabbitMQConfig.RK_COMMANDE_ANNULEE, creerEvent("CommandeAnnulee", commande, motif));
    }

    private CommandeEvent creerEvent(String type, Commande commande, String motif) {
        return new CommandeEvent(
                type,
                commande.getId(),
                commande.getClientId(),
                commande.getRestaurantId(),
                commande.getMontantTotal(),
                commande.getModePaiement() != null ? commande.getModePaiement().name() : null,
                commande.getStatut() != null ? commande.getStatut().name() : null,
                motif,
                commande.getLignes().stream()
                        .map(ligne -> new LigneEvent(
                                ligne.getProduitId(),
                                ligne.getNomProduit(),
                                ligne.getQuantite(),
                                ligne.getPrixUnitaire()))
                        .toList(),
                LocalDateTime.now()
        );
    }

    private void publier(String routingKey, CommandeEvent event) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    envoyer(routingKey, event);
                }
            });
        } else {
            envoyer(routingKey, event);
        }
    }

    private void envoyer(String routingKey, CommandeEvent event) {
        try {
            rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE, routingKey, event);
            log.info("Événement publié [{}] pour la commande {}", routingKey, event.commandeId());
        } catch (AmqpException exception) {
            log.warn("RabbitMQ indisponible : événement [{}] de la commande {} non publié ({})",
                    routingKey, event.commandeId(), exception.getMessage());
        }
    }
}
