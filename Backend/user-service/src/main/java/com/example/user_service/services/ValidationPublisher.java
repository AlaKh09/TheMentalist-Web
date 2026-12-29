package com.example.user_service.services;

import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import tools.jackson.databind.json.JsonMapper;

@Component
public class ValidationPublisher {
    public record Validation(Long utilisateurId, String role, Long livreurId) {}

    private final RabbitTemplate rabbit;
    private final JsonMapper mapper;

    public ValidationPublisher(RabbitTemplate rabbit, JsonMapper mapper) {
        this.rabbit = rabbit;
        this.mapper = mapper;
    }

    @TransactionalEventListener(fallbackExecution = true)
    public void envoyer(Validation validation) {
        rabbit.send("foodexpress.events", "utilisateur.valide",
                MessageBuilder.withBody(mapper.writeValueAsBytes(validation))
                        .setContentType("application/json").build());
    }
}
