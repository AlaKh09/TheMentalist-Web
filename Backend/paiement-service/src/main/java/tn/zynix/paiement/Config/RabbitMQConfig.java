package tn.zynix.paiement.Config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String PAIEMENT_EXCHANGE = "foodexpress.events";

    public static final String COMMANDE_PAIEMENT_QUEUE = "commande.paiement.queue";
    public static final String PORTEFEUILLE_REMBOURSE_QUEUE = "portefeuille.rembourse.queue";

    public static final String ROUTING_KEY_CONFIRME = "paiement.accepte";
    public static final String ROUTING_KEY_REFUSE = "paiement.refuse";
    public static final String ROUTING_KEY_REMBOURSE = "paiement.rembourse";

    @Bean
    public TopicExchange paiementExchange() {
        return new TopicExchange(PAIEMENT_EXCHANGE, true, false);
    }

    @Bean
    public Queue commandePaiementQueue() {
        return new Queue(COMMANDE_PAIEMENT_QUEUE, true);
    }

    @Bean
    public Queue portefeuilleRembourseQueue() {
        return new Queue(PORTEFEUILLE_REMBOURSE_QUEUE, true);
    }

    @Bean
    public Binding bindingCommande(Queue commandePaiementQueue, TopicExchange paiementExchange) {
        return BindingBuilder.bind(commandePaiementQueue).to(paiementExchange).with("paiement.*");
    }

    @Bean
    public Binding bindingPortefeuilleRembourse(Queue portefeuilleRembourseQueue, TopicExchange paiementExchange) {
        return BindingBuilder.bind(portefeuilleRembourseQueue)
                .to(paiementExchange)
                .with(ROUTING_KEY_REMBOURSE);
    }
}
