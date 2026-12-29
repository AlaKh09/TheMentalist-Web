package tn.zynix.paiement.Producer;

import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import tn.zynix.paiement.Config.RabbitMQConfig;
import tn.zynix.paiement.Model.Paiement;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

@Service
public class PaiementProducer {
    private final RabbitTemplate rabbit;
    private final ObjectMapper mapper;

    public PaiementProducer(RabbitTemplate rabbit, ObjectMapper mapper) {
        this.rabbit = rabbit;
        this.mapper = mapper;
    }

    public void publierDecision(Paiement paiement) {
        String key = switch (paiement.getStatut()) {
            case ACCEPTE -> RabbitMQConfig.ROUTING_KEY_CONFIRME;
            case REFUSE -> RabbitMQConfig.ROUTING_KEY_REFUSE;
            default -> throw new IllegalArgumentException("Décision de paiement attendue");
        };
        envoyer(key, new Decision(java.util.UUID.randomUUID().toString(), paiement.getClientId(), paiement.getId(), paiement.getCommandeId(),
                paiement.getMontant(), paiement.getStatut().name(),
                paiement.getStatut() == tn.zynix.paiement.Model.StatutPaiement.REFUSE
                        && paiement.getCarteMasquee() != null ? "SIMULATION_REESSAYABLE" : null));
    }

    public void publierPaiementRembourse(String paiementId, Long commandeId, Long clientId,
                                        double montant, String motif) {
        envoyer(RabbitMQConfig.ROUTING_KEY_REMBOURSE, new Remboursement(
                RabbitMQConfig.ROUTING_KEY_REMBOURSE, paiementId, commandeId, clientId, montant, motif));
    }

    private void envoyer(String key, Object event) {
        try {
            rabbit.send(RabbitMQConfig.PAIEMENT_EXCHANGE, key,
                    MessageBuilder.withBody(mapper.writeValueAsBytes(event))
                            .setContentType(MessageProperties.CONTENT_TYPE_JSON).build());
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Événement de paiement invalide", e);
        }
    }

    private record Decision(String eventId, Long clientId, String paiementId, Long commandeId, double montant, String statut, String motif) {}
    private record Remboursement(String event, String paiementId, Long commandeId, Long clientId,
                                 double montant, String motif) {}
}
