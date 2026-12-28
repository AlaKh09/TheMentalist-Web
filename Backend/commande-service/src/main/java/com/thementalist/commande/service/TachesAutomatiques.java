package com.thementalist.commande.service;

import com.thementalist.commande.client.ContactInterneClient;
import com.thementalist.commande.client.LivraisonInterneClient;
import com.thementalist.commande.entity.*;
import com.thementalist.commande.repository.CommandeRepository;
import com.thementalist.commande.repository.MailEnvoyeRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.annotation.Transactional;

/** Toutes les 10 s : assigne les commandes sans livreur et envoie les mails de fin de commande. */
@Configuration
@EnableScheduling
public class TachesAutomatiques {
    private static final Logger LOG = LoggerFactory.getLogger(TachesAutomatiques.class);

    private final CommandeRepository commandes;
    private final MailEnvoyeRepository envoyes;
    private final LivraisonInterneClient livraisons;
    private final ContactInterneClient contacts;
    private final ObjectProvider<JavaMailSender> mail;
    private boolean initialise = false;

    @org.springframework.beans.factory.annotation.Autowired
    private PortefeuilleClientService portefeuille;
    @Value("${foodexpress.cle-interne:fx-interne-dev}")
    private String cle;
    @Value("${spring.mail.username:}")
    private String expediteur;

    public TachesAutomatiques(CommandeRepository commandes, MailEnvoyeRepository envoyes,
            LivraisonInterneClient livraisons, ContactInterneClient contacts, ObjectProvider<JavaMailSender> mail) {
        this.commandes = commandes;
        this.envoyes = envoyes;
        this.livraisons = livraisons;
        this.contacts = contacts;
        this.mail = mail;
    }

    @Scheduled(fixedDelay = 10000, initialDelay = 30000)
    public void assigner() {
        for (Commande c : commandes.findAll()) {
            if (c.getStatut() != StatutCommande.CONFIRMEE) continue;
            try {
                livraisons.assigner(c.getId(), cle);
            } catch (Exception e) {
                LOG.warn("Assignation automatique impossible (commande {}) : {}", c.getId(), e.getMessage());
            }
        }
    }

    @Scheduled(fixedDelay = 10000, initialDelay = 20000)
    @Transactional
    public void envoyerMails() {
        for (Commande c : commandes.findAll()) {
            boolean livree = c.getStatut() == StatutCommande.LIVREE;
            if (!livree && c.getStatut() != StatutCommande.ANNULEE) continue;
            if (envoyes.existsById(c.getId())) continue;
            // au démarrage, les anciennes commandes ne déclenchent pas de mail
            if (!initialise) {
                envoyes.save(new MailEnvoye(c.getId()));
                continue;
            }
            JavaMailSender expedition = mail.getIfAvailable();
            if (expedition == null || expediteur.isBlank()) continue;
            try {
                var client = contacts.contact(c.getClientId(), cle);
                StringBuilder texte = new StringBuilder("Bonjour " + client.get("prenom") + ",\n\n")
                        .append(livree ? "Votre commande a été livrée 😊" : "Votre commande n'a pas été livrée : elle a été annulée 😞")
                        .append("\n\nCommande n° ").append(c.getId()).append("\n");
                c.getLignes().forEach(l -> texte.append("- ").append(l.getQuantite()).append(" x ")
                        .append(l.getNomProduit()).append(" (").append(l.getPrixUnitaire()).append(" DT)\n"));
                double reduction = portefeuille.reduction(c.getId());
                if (reduction > 0) {
                    texte.append("Compensation utilisée : -").append(reduction).append(" DT\nPayé : ")
                            .append(c.getMontantTotal() - reduction).append(" DT\n");
                }
                texte.append("Total : ").append(c.getMontantTotal()).append(" DT\nAdresse : ")
                        .append(c.getAdresseLivraison()).append("\n\nFoodExpress");
                SimpleMailMessage message = new SimpleMailMessage();
                message.setFrom(expediteur);
                message.setTo(client.get("email"));
                message.setSubject((livree ? "😊 Commande livrée" : "😞 Commande annulée") + " n° " + c.getId());
                message.setText(texte.toString());
                expedition.send(message);
                envoyes.save(new MailEnvoye(c.getId()));
            } catch (Exception e) {
                LOG.warn("Mail non envoyé (commande {}) : {}", c.getId(), e.getMessage());
            }
        }
        initialise = true;
    }
}
