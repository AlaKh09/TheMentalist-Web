package com.example.user_service.notifications;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.*;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;
import java.math.BigDecimal;
import java.math.RoundingMode;

@Component
public class NotificationListener {
    private final NotificationStore store;
    private final JsonMapper mapper;

    public NotificationListener(NotificationStore store, JsonMapper mapper) {
        this.store = store;
        this.mapper = mapper;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Event(Long clientId, Long commandeId, Long livraisonId, Long livreurUserId,
                 String eventId, BigDecimal montant) {}

    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(value = "user.notifications.queue", durable = "true"),
            exchange = @Exchange(value = "foodexpress.events", type = "topic"),
            key = {"livraison.assignee", "livraison.demarree", "livraison.terminee",
                   "paiement.accepte", "paiement.refuse", "commande.annulee", "portefeuille.bloque"}))
    public void recevoir(Message message) {
        String key = message.getMessageProperties().getReceivedRoutingKey();
        Event e;
        try {
            e = mapper.readValue(message.getBody(), Event.class);
        } catch (RuntimeException ex) {
            throw new AmqpRejectAndDontRequeueException("Notification JSON invalide", ex);
        }
        if (e == null || key == null) return;
        boolean wallet = key.equals("portefeuille.bloque");
        Long user = wallet ? e.livreurUserId() : e.clientId();
        if (user == null || user <= 0 || (!wallet && (e.commandeId() == null || e.commandeId() <= 0))) return;
        String order = "commande n° " + e.commandeId();
        String texte = switch (key) {
            case "livraison.assignee" -> "Un livreur a été affecté à votre " + order + ".";
            case "livraison.demarree" -> "Votre " + order + " est en route.";
            case "livraison.terminee" -> "Votre " + order + " a été livrée.";
            case "paiement.accepte" -> "Paiement accepté" + (e.montant() == null ? "" : " de "
                    + e.montant().setScale(3, RoundingMode.HALF_UP).toPlainString().replace('.', ',') + " DT")
                    + " pour votre " + order + ".";
            case "paiement.refuse" -> "Paiement refusé pour votre " + order + ".";
            case "commande.annulee" -> "Votre " + order + " a été annulée.";
            case "portefeuille.bloque" -> "Votre caisse a atteint le plafond. Versez les espèces pour débloquer votre portefeuille.";
            default -> null;
        };
        if (texte == null) return;
        // Une nouvelle tentative de paiement a son propre identifiant, contrairement à une relivraison AMQP.
        Object id = key.startsWith("paiement.") ? e.eventId() :
                (key.equals("commande.annulee") ? e.commandeId() : e.livraisonId());
        if (id == null || id.toString().isBlank() || id.toString().length() > 80) return;
        store.ajouter(user, key + ":" + id, key, wallet ? null : e.commandeId(), texte);
    }
}
