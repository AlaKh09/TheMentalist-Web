package com.thementalist.commande.controller;

import com.thementalist.commande.entity.*;
import com.thementalist.commande.exception.AccesInterditException;
import com.thementalist.commande.exception.CommandeInvalideException;
import com.thementalist.commande.repository.*;
import com.thementalist.commande.service.PortefeuilleClientService;
import com.thementalist.commande.service.UtilisateurCourant;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** Chat d'aide, compensations et portefeuille client. */
@RestController
@RequestMapping("/api/commandes")
@Transactional
public class AideController {
    public record Demande(Long commandeId, String motif, String message) {}

    private final ConversationRepository conversations;
    private final MessageRepository messages;
    private final CompensationRepository compensations;
    private final CommandeRepository commandes;
    private final PortefeuilleClientService portefeuille;
    private final UtilisateurCourant courant;

    public AideController(ConversationRepository conversations, MessageRepository messages,
            CompensationRepository compensations, CommandeRepository commandes,
            PortefeuilleClientService portefeuille, UtilisateurCourant courant) {
        this.conversations = conversations;
        this.messages = messages;
        this.compensations = compensations;
        this.commandes = commandes;
        this.portefeuille = portefeuille;
        this.courant = courant;
    }

    @GetMapping("/reductions/{commandeId}")
    public Map<String, Double> reduction(@PathVariable("commandeId") Long commandeId) {
        return Map.of("montant", portefeuille.reduction(commandeId));
    }

    @GetMapping("/aide/solde")
    public Map<String, Double> solde() {
        return Map.of("solde", portefeuille.solde(courant.idClientConnecte()));
    }

    /** Conversation ouverte du client (il n'a pas accès à l'historique). */
    @GetMapping("/aide/conversation")
    public ResponseEntity<Conversation> ouverte() {
        Long moi = courant.idClientConnecte();
        return conversations.findAll().stream()
                .filter(c -> c.isOuverte() && c.getClientId().equals(moi))
                .findFirst().map(ResponseEntity::ok).orElse(ResponseEntity.noContent().build());
    }

    @PostMapping("/aide/conversation")
    public Conversation creer(@RequestBody Demande demande) {
        Long moi = courant.idClientConnecte();
        if (conversations.findAll().stream().anyMatch(c -> c.isOuverte() && c.getClientId().equals(moi))) {
            throw new CommandeInvalideException("Une conversation est déjà ouverte");
        }
        Conversation c = new Conversation();
        c.setClientId(moi);
        if (demande.commandeId() != null) {
            Commande commande = commandes.findById(demande.commandeId())
                    .filter(x -> x.getClientId().equals(moi))
                    .orElseThrow(() -> new AccesInterditException("Cette commande ne vous appartient pas"));
            c.setCommandeId(commande.getId());
            c.setMotif(demande.motif());
        }
        Conversation enregistree = conversations.save(c);
        ajouter(enregistree, "CLIENT", demande.message());
        return enregistree;
    }

    @GetMapping("/aide/conversations")
    public List<Conversation> toutes(Authentication auth) {
        exigerAdmin(auth);
        return conversations.findAll().stream()
                .sorted(Comparator.comparing(Conversation::getId).reversed()).toList();
    }

    @GetMapping("/aide/conversations/{id}/messages")
    public List<Message> lire(@PathVariable("id") Long id, Authentication auth) {
        acceder(id, auth);
        return messages.findAll().stream().filter(m -> m.getConversationId().equals(id))
                .sorted(Comparator.comparing(Message::getId)).toList();
    }

    @PostMapping("/aide/conversations/{id}/messages")
    public void envoyer(@PathVariable("id") Long id, @RequestBody Demande demande, Authentication auth) {
        Conversation c = acceder(id, auth);
        if (!c.isOuverte()) throw new CommandeInvalideException("Conversation fermée");
        ajouter(c, estAdmin(auth) ? "ADMIN" : "CLIENT", demande.message());
    }

    @PostMapping("/aide/conversations/{id}/fermer")
    public void fermer(@PathVariable("id") Long id, Authentication auth) {
        acceder(id, auth).setOuverte(false);
    }

    /** montant = 0 : pas de compensation. */
    @PostMapping("/aide/conversations/{id}/compensation")
    public void compenser(@PathVariable("id") Long id, @RequestParam("montant") double montant, Authentication auth) {
        exigerAdmin(auth);
        Conversation c = acceder(id, auth);
        if (c.isOuverte() || c.getCommandeId() == null || c.isCompensationDecidee()) {
            throw new CommandeInvalideException("Aucune compensation à décider pour cette conversation");
        }
        if (!(montant >= 0)) {
            throw new CommandeInvalideException("Montant invalide");
        }
        if (montant > 0) {
            Commande commande = commandes.findById(c.getCommandeId())
                    .orElseThrow(() -> new CommandeInvalideException("Commande introuvable"));
            if (commande.getStatut() != StatutCommande.LIVREE) {
                throw new CommandeInvalideException("Compensation réservée aux commandes livrées");
            }
            if (montant > commande.getMontantTotal()) {
                throw new CommandeInvalideException("Le montant dépasse le total de la commande");
            }
            if (compensations.findAll().stream().anyMatch(x -> x.getCommandeId().equals(commande.getId()))) {
                throw new CommandeInvalideException("Cette commande a déjà été compensée");
            }
            Compensation x = new Compensation();
            x.setConversationId(id);
            x.setClientId(c.getClientId());
            x.setCommandeId(commande.getId());
            x.setMontant(montant);
            compensations.save(x);
            portefeuille.crediter(c.getClientId(), montant);
        }
        c.setCompensationDecidee(true);
    }

    @GetMapping("/aide/compensations")
    public List<Compensation> compensations(Authentication auth) {
        exigerAdmin(auth);
        return compensations.findAll();
    }

    private void ajouter(Conversation c, String auteur, String texte) {
        if (texte == null || texte.isBlank() || texte.length() > 1000) {
            throw new CommandeInvalideException("Message vide ou trop long");
        }
        Message m = new Message();
        m.setConversationId(c.getId());
        m.setAuteur(auteur);
        m.setTexte(texte.trim());
        messages.save(m);
    }

    /** L'admin accède à tout ; le client seulement à SA conversation encore ouverte. */
    private Conversation acceder(Long id, Authentication auth) {
        Conversation c = conversations.findById(id)
                .orElseThrow(() -> new CommandeInvalideException("Conversation introuvable"));
        if (!estAdmin(auth) && (!c.isOuverte() || !c.getClientId().equals(courant.idClientConnecte()))) {
            throw new AccesInterditException("Conversation inaccessible");
        }
        return c;
    }

    private static boolean estAdmin(Authentication auth) {
        return auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }

    private static void exigerAdmin(Authentication auth) {
        if (!estAdmin(auth)) throw new AccesInterditException("Réservé à l'administrateur");
    }
}
