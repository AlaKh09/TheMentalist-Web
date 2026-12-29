package tn.esprit.restaurantmicroservice.messaging.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tn.esprit.restaurantmicroservice.messaging.event.CommandeCreatedEvent;

@Component
public class RestaurantEventConsumer {

    private final tn.esprit.restaurantmicroservice.repository.ProduitRepository produits;
    private final tn.esprit.restaurantmicroservice.repository.CommandeComptabiliseeRepository dejaTraitees;

    public RestaurantEventConsumer(tn.esprit.restaurantmicroservice.repository.ProduitRepository produits,
            tn.esprit.restaurantmicroservice.repository.CommandeComptabiliseeRepository dejaTraitees) {
        this.produits = produits;
        this.dejaTraitees = dejaTraitees;
    }

    @org.springframework.transaction.annotation.Transactional
    @RabbitListener(queues = "${foodexpress.rabbitmq.commande-queue:restaurant.commande.queue}")
    public void onCommandeCreated(CommandeCreatedEvent event) {
        if (event.commandeId() == null || event.lignes() == null || dejaTraitees.existsById(event.commandeId())) return;
        dejaTraitees.saveAndFlush(new tn.esprit.restaurantmicroservice.entity.CommandeComptabilisee(event.commandeId()));
        for (var ligne : event.lignes()) {
            if (ligne.quantite() != null && ligne.quantite() > 0) {
                produits.compter(ligne.produitId(), event.restaurantId(), ligne.quantite());
            }
        }
    }
}
