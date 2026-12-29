package com.thementalist.portefeuille.messaging;

import com.thementalist.portefeuille.config.RabbitMQConfig;
import com.thementalist.portefeuille.exception.RequeteInvalideException;
import com.thementalist.portefeuille.messaging.event.LivraisonEvent;
import com.thementalist.portefeuille.service.PortefeuilleService;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

/**
 * livraison.terminee -> crédite le gain du livreur (fraisLivraison, ou portefeuille.frais-livraison-defaut).
 * Message invalide, inconnu ou doublon : WARN et message ignoré.
 */
@Component
@ConditionalOnProperty(name = "portefeuille.rabbitmq.enabled", havingValue = "true")
public class LivraisonListener {
    private static final Logger log = LoggerFactory.getLogger(LivraisonListener.class);

    private final PortefeuilleService portefeuilleService;
    private final RabbitTemplate rabbit;
    private final double fraisLivraisonDefaut;

    public LivraisonListener(
            PortefeuilleService portefeuilleService, RabbitTemplate rabbit,
            @Value("${portefeuille.frais-livraison-defaut:5.0}") double fraisLivraisonDefaut
    ) {
        this.rabbit = rabbit;
        this.portefeuilleService = portefeuilleService;
        this.fraisLivraisonDefaut = fraisLivraisonDefaut;
    }

    @RabbitListener(queues = RabbitMQConfig.QUEUE_LIVRAISON)
    public void recevoir(@Payload LivraisonEvent event,
                         @Header(AmqpHeaders.RECEIVED_ROUTING_KEY) String routingKey) {
        log.info("Message reçu [{}] : {}", routingKey, event);
        if (!RabbitMQConfig.RK_LIVRAISON_TERMINEE.equals(routingKey)) {
            log.warn("Routing key inconnue [{}] : message ignoré", routingKey);
            return;
        }
        if (event == null || event.livreurId() == null || event.livraisonId() == null) {
            log.warn("Message [{}] ignoré : livreurId ou livraisonId manquant", routingKey);
            return;
        }
        double montant = event.fraisLivraison() != null ? event.fraisLivraison() : fraisLivraisonDefaut;
        try {
            PortefeuilleService.GainResultat resultat =
                    portefeuilleService.crediterGain(event.livreurId(), event.livraisonId(), montant);
            if (resultat.nouveau() && portefeuilleService.encaisser(event.livreurId(), event.montantEspeces())
                    && event.livreurUserId() != null) {
                rabbit.convertAndSend(RabbitMQConfig.EXCHANGE, "portefeuille.bloque", java.util.Map.of(
                        "livraisonId", event.livraisonId(), "livreurUserId", event.livreurUserId()));
            }
            if (!resultat.nouveau()) {
                log.warn("Doublon ignoré : la livraison {} a déjà été créditée", event.livraisonId());
            }
        } catch (RequeteInvalideException | DataIntegrityViolationException exception) {
            log.warn("Message [{}] ignoré pour la livraison {} : {}",
                    routingKey, event.livraisonId(), exception.getMessage());
        }
    }
}
