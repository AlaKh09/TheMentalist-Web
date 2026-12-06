package com.thementalist.portefeuille.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Même contrat que commande-service : TopicExchange durable "foodexpress.events", messages JSON.
 * Portefeuille consomme livraison.terminee et utilisateur.inscrit.
 */
@Configuration
@ConditionalOnProperty(name = "portefeuille.rabbitmq.enabled", havingValue = "true")
public class RabbitMQConfig {

    public static final String EXCHANGE = "foodexpress.events";

    public static final String RK_LIVRAISON_TERMINEE = "livraison.terminee";
    public static final String RK_UTILISATEUR_INSCRIT = "utilisateur.inscrit";

    public static final String QUEUE_LIVRAISON = "portefeuille.livraison.queue";
    public static final String QUEUE_UTILISATEUR = "portefeuille.utilisateur.queue";

    @Bean
    public TopicExchange foodexpressExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    @Bean
    public Queue portefeuilleLivraisonQueue() {
        return QueueBuilder.durable(QUEUE_LIVRAISON).build();
    }

    @Bean
    public Queue portefeuilleUtilisateurQueue() {
        return QueueBuilder.durable(QUEUE_UTILISATEUR).build();
    }

    @Bean
    public Binding livraisonTermineeBinding(Queue portefeuilleLivraisonQueue, TopicExchange foodexpressExchange) {
        return BindingBuilder.bind(portefeuilleLivraisonQueue).to(foodexpressExchange).with(RK_LIVRAISON_TERMINEE);
    }

    @Bean
    public Binding utilisateurInscritBinding(Queue portefeuilleUtilisateurQueue, TopicExchange foodexpressExchange) {
        return BindingBuilder.bind(portefeuilleUtilisateurQueue).to(foodexpressExchange).with(RK_UTILISATEUR_INSCRIT);
    }

    /** JSON via Jackson 3 (Spring AMQP 4), utilisé automatiquement par les @RabbitListener. */
    @Bean
    public MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }
}
