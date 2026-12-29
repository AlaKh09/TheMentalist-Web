package tn.zynix.paiement.Service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.*;
import org.springframework.stereotype.Component;
import tn.zynix.paiement.Model.*;
import tn.zynix.paiement.Repository.PaiementRepository;

@Component
@RequiredArgsConstructor
public class AnnulationListener {
    private final PaiementRepository paiements;
    private final PaiementService service;
    private final ObjectMapper mapper;

    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(value = "paiement.commande.queue", durable = "true"),
            exchange = @Exchange(value = "foodexpress.events", type = "topic"),
            key = "commande.annulee"))
    public void annuler(Message message) throws java.io.IOException {
        var event = mapper.readTree(message.getBody());
        long id = event.path("commandeId").asLong();
        if (id <= 0) return;
        paiements.findByCommandeId(id)
                .filter(p -> p.getType() == ModePaiement.EN_LIGNE_SIMULE && p.getCompensation() == null)
                .filter(p -> p.getStatut() == StatutPaiement.ACCEPTE || p.getStatut() == StatutPaiement.PAYE)
                .ifPresent(p -> {
                    Compensation remboursement = new Compensation();
                    remboursement.setMotif(event.path("motif").asText("Commande annulée"));
                    service.ajouterCompensation(p.getId(), remboursement);
                });
    }
}
