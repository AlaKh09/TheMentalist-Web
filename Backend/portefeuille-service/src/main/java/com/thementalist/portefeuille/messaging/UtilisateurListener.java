package com.thementalist.portefeuille.messaging;

import com.thementalist.portefeuille.config.RabbitMQConfig;
import com.thementalist.portefeuille.messaging.event.UtilisateurEvent;
import com.thementalist.portefeuille.service.PortefeuilleService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

/**
 * utilisateur.valide -> si role = LIVREUR (sans tenir compte de la casse), crée son portefeuille.
 * Autre rôle : ignoré. Message invalide, inconnu ou doublon : WARN et message ignoré.
 */
@Component
@ConditionalOnProperty(name = "portefeuille.rabbitmq.enabled", havingValue = "true")
public class UtilisateurListener {
    private static final Logger log = LoggerFactory.getLogger(UtilisateurListener.class);

    private final PortefeuilleService portefeuilleService;

    public UtilisateurListener(PortefeuilleService portefeuilleService) {
        this.portefeuilleService = portefeuilleService;
    }

    @RabbitListener(queues = RabbitMQConfig.QUEUE_UTILISATEUR)
    public void recevoir(@Payload UtilisateurEvent event,
                         @Header(AmqpHeaders.RECEIVED_ROUTING_KEY) String routingKey) {
        log.info("Message reçu [{}] : {}", routingKey, event);
        if (!RabbitMQConfig.RK_UTILISATEUR_VALIDE.equals(routingKey)) {
            log.warn("Routing key inconnue [{}] : message ignoré", routingKey);
            return;
        }
        if (event == null || event.utilisateurId() == null) {
            log.warn("Message [{}] ignoré : utilisateurId manquant", routingKey);
            return;
        }
        if (!"LIVREUR".equalsIgnoreCase(event.role())) {
            log.info("Utilisateur {} de rôle {} : pas de portefeuille", event.utilisateurId(), event.role());
            return;
        }
        if (event.livreurId() == null || event.livreurId() <= 0) return;
        try {
            if (portefeuilleService.creerSiAbsent(event.livreurId())) {
                log.info("Portefeuille créé pour le livreur {}", event.livreurId());
            } else {
                log.warn("Doublon ignoré : le livreur {} a déjà un portefeuille", event.livreurId());
            }
        } catch (DataIntegrityViolationException exception) {
            log.warn("Doublon ignoré : le livreur {} a déjà un portefeuille", event.livreurId());
        }
    }

    // Le remboursement appartient au client. Aucun mouvement sur la caisse du livreur.
    @RabbitListener(bindings = @org.springframework.amqp.rabbit.annotation.QueueBinding(
            value = @org.springframework.amqp.rabbit.annotation.Queue(value = "portefeuille.rembourse.queue", durable = "true"),
            exchange = @org.springframework.amqp.rabbit.annotation.Exchange(value = "foodexpress.events", type = "topic"),
            key = "paiement.rembourse"))
    public void journaliserRemboursement(@Payload java.util.Map<String, Object> event) {
        log.info("Remboursement reçu pour la commande {} (paiement {})", event.get("commandeId"), event.get("paiementId"));
    }
}
