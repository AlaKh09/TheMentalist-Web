package tn.esprit.restaurantmicroservice.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    @Value("${foodexpress.rabbitmq.exchange:foodexpress.events}")
    private String exchangeName;

    @Value("${foodexpress.rabbitmq.restaurant-queue:restaurant.events.queue}")
    private String restaurantQueueName;

    @Value("${foodexpress.rabbitmq.commande-queue:restaurant.commande.queue}")
    private String commandeQueueName;

    @Value("${foodexpress.rabbitmq.routing-key.restaurant-updated:restaurant.updated}")
    private String restaurantUpdatedKey;

    @Value("${foodexpress.rabbitmq.routing-key.produit-updated:produit.updated}")
    private String produitUpdatedKey;

    @Value("${foodexpress.rabbitmq.routing-key.commande-created:commande.created}")
    private String commandeCreatedKey;

    @Bean
    public TopicExchange foodExpressExchange() {
        return new TopicExchange(exchangeName, true, false);
    }

    @Bean
    public Queue restaurantEventsQueue() {
        return QueueBuilder.durable(restaurantQueueName).build();
    }

    @Bean
    public Queue restaurantCommandeQueue() {
        return QueueBuilder.durable(commandeQueueName).build();
    }

    @Bean
    public Binding restaurantUpdatedBinding(Queue restaurantEventsQueue, TopicExchange foodExpressExchange) {
        return BindingBuilder.bind(restaurantEventsQueue)
                .to(foodExpressExchange)
                .with(restaurantUpdatedKey);
    }

    @Bean
    public Binding produitUpdatedBinding(Queue restaurantEventsQueue, TopicExchange foodExpressExchange) {
        return BindingBuilder.bind(restaurantEventsQueue)
                .to(foodExpressExchange)
                .with(produitUpdatedKey);
    }

    @Bean
    public Binding commandeCreatedBinding(Queue restaurantCommandeQueue, TopicExchange foodExpressExchange) {
        return BindingBuilder.bind(restaurantCommandeQueue)
                .to(foodExpressExchange)
                .with(commandeCreatedKey);
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }
}