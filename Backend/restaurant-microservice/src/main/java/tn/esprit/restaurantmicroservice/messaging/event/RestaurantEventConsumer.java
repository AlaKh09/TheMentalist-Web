package tn.esprit.restaurantmicroservice.messaging.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tn.esprit.restaurantmicroservice.messaging.event.CommandeCreatedEvent;

@Component
public class RestaurantEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(RestaurantEventConsumer.class);

    @RabbitListener(queues = "${foodexpress.rabbitmq.commande-queue:restaurant.commande.queue}")
    public void onCommandeCreated(CommandeCreatedEvent event) {
        log.info(
                "Received CommandeCreatedEvent: commandeId={}, restaurantId={}, montantTotal={}",
                event.commandeId(),
                event.restaurantId(),
                event.montantTotal()
        );
    }
}