package tn.esprit.restaurantmicroservice.messaging.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tn.esprit.restaurantmicroservice.messaging.event.ProduitUpdatedEvent;
import tn.esprit.restaurantmicroservice.messaging.event.RestaurantUpdatedEvent;

@Component
public class RestaurantEventProducer {

    private static final Logger log = LoggerFactory.getLogger(RestaurantEventProducer.class);

    private final RabbitTemplate rabbitTemplate;

    @Value("${foodexpress.rabbitmq.exchange:foodexpress.events}")
    private String exchangeName;

    @Value("${foodexpress.rabbitmq.routing-key.restaurant-updated:restaurant.updated}")
    private String restaurantUpdatedKey;

    @Value("${foodexpress.rabbitmq.routing-key.produit-updated:produit.updated}")
    private String produitUpdatedKey;

    public RestaurantEventProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publishRestaurantUpdated(RestaurantUpdatedEvent event) {
        log.info("Publishing {} to {} [{}]", event, exchangeName, restaurantUpdatedKey);
        rabbitTemplate.convertAndSend(exchangeName, restaurantUpdatedKey, event);
    }

    public void publishProduitUpdated(ProduitUpdatedEvent event) {
        log.info("Publishing {} to {} [{}]", event, exchangeName, produitUpdatedKey);
        rabbitTemplate.convertAndSend(exchangeName, produitUpdatedKey, event);
    }
}