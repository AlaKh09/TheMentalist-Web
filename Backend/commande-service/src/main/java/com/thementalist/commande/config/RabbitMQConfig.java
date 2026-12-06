package com.thementalist.commande.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Contrat commun FoodExpress : un TopicExchange "foodexpress.events".
 * Commande publie commande.creee / commande.confirmee / commande.annulee
 * et consomme paiement.* et livraison.*.
 */
@Configuration
@ConditionalOnProperty(name = "foodexpress.rabbitmq.enabled", havingValue = "true")
public class RabbitMQConfig {

    public static final String EXCHANGE = "foodexpress.events";

    public static final String RK_COMMANDE_CREEE = "commande.creee";
    public static final String RK_COMMANDE_CONFIRMEE = "commande.confirmee";
    public static final String RK_COMMANDE_ANNULEE = "commande.annulee";

    public static final String RK_PAIEMENT_ACCEPTE = "paiement.accepte";
    public static final String RK_PAIEMENT_REFUSE = "paiement.refuse";
    public static final String RK_LIVRAISON_DEMARREE = "livraison.demarree";
    public static final String RK_LIVRAISON_TERMINEE = "livraison.terminee";

    public static final String QUEUE_PAIEMENT = "commande.paiement.queue";
    public static final String QUEUE_LIVRAISON = "commande.livraison.queue";

    @Bean
    public TopicExchange foodexpressExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    @Bean
    public Queue commandePaiementQueue() {
        return QueueBuilder.durable(QUEUE_PAIEMENT).build();
    }

    @Bean
    public Queue commandeLivraisonQueue() {
        return QueueBuilder.durable(QUEUE_LIVRAISON).build();
    }

    @Bean
    public Binding paiementBinding(Queue commandePaiementQueue, TopicExchange foodexpressExchange) {
        return BindingBuilder.bind(commandePaiementQueue).to(foodexpressExchange).with("paiement.*");
    }

    @Bean
    public Binding livraisonBinding(Queue commandeLivraisonQueue, TopicExchange foodexpressExchange) {
        return BindingBuilder.bind(commandeLivraisonQueue).to(foodexpressExchange).with("livraison.*");
    }

    /** JSON via Jackson 3 (Spring AMQP 4) : les dates java.time sont gérées nativement (format ISO). */
    @Bean
    public MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory, MessageConverter jsonMessageConverter) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(jsonMessageConverter);
        template.setExchange(EXCHANGE);
        return template;
    }
}
