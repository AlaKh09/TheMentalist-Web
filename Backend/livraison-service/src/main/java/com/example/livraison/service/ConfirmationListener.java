package com.example.livraison.service;

import com.example.livraison.client.InterneClients;
import com.example.livraison.entity.AssignationEnAttente;
import com.example.livraison.repository.AssignationRepository;
import com.example.livraison.repository.LivraisonRepository;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@EnableScheduling
public class ConfirmationListener {
    private final AssignationRepository attente;
    private final LivraisonRepository livraisons;
    private final LivraisonService service;
    private final InterneClients clients;
    private final String cle;

    public ConfirmationListener(AssignationRepository attente, LivraisonRepository livraisons,
            LivraisonService service, InterneClients clients,
            @Value("${foodexpress.cle-interne:fx-interne-dev}") String cle) {
        this.attente = attente;
        this.livraisons = livraisons;
        this.service = service;
        this.clients = clients;
        this.cle = cle;
    }

    @com.fasterxml.jackson.annotation.JsonIgnoreProperties(ignoreUnknown = true)
    public record Confirmation(Long commandeId) {}

    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(value = "livraison.commande.queue", durable = "true"),
            exchange = @Exchange(value = "foodexpress.events", type = "topic"),
            key = "commande.confirmee"))
    public void recevoir(Confirmation event) {
        if (event.commandeId() != null && event.commandeId() > 0) {
            attente.save(new AssignationEnAttente(event.commandeId()));
        }
    }

    // Les demandes restent en base si les livreurs sont occupés ou un service indisponible.
    @Scheduled(fixedDelay = 5000)
    public void affecter() {
        for (var demande : attente.findAll(org.springframework.data.domain.Sort.by("commandeId"))) {
            Long id = demande.getCommandeId();
            try {
                if (!livraisons.existsByCommandeId(id)) {
                    var commande = clients.commande(id);
                    var statut = commande.get("statut");
                    if (statut == null) continue;
                    if ("CONFIRMEE".equals(statut)) {
                        service.assignerAutomatiquement(id, cle, commande);
                        if (!livraisons.existsByCommandeId(id)) continue;
                    }
                }
                attente.deleteById(id);
            } catch (RuntimeException e) {
                LoggerFactory.getLogger(getClass()).warn("Assignation différée pour commande {}", id, e);
            }
        }
    }
}
