package com.thementalist.commande.messaging;

import org.slf4j.LoggerFactory;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.springframework.amqp.rabbit.annotation.*;
import org.springframework.stereotype.Component;

@Component
public class CatalogueListener {
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record MiseAJour(Long restaurantId, Long produitId) {}

    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(value = "restaurant.events.queue", durable = "true"),
            exchange = @Exchange(value = "foodexpress.events", type = "topic"),
            key = {"produit.updated", "restaurant.updated"}))
    public void journaliser(MiseAJour event) {
        LoggerFactory.getLogger(getClass()).info("Catalogue mis à jour restaurant={} produit={}",
                event.restaurantId(), event.produitId());
    }
}
