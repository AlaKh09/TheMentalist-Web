package tn.zynix.paiement.Service;

import feign.FeignException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tn.zynix.paiement.Client.CommandeClient;
import tn.zynix.paiement.Client.CommandeDto;
import tn.zynix.paiement.DTO.PaiementRequest;
import tn.zynix.paiement.Model.Compensation;
import tn.zynix.paiement.Model.ModePaiement;
import tn.zynix.paiement.Model.Paiement;
import tn.zynix.paiement.Model.StatutPaiement;
import tn.zynix.paiement.Producer.PaiementProducer;
import tn.zynix.paiement.Repository.PaiementRepository;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class PaiementService {

    private final PaiementRepository repo;
    private final CommandeClient commandeClient;
    private final PaiementProducer paiementProducer;

    // false = do not call the Commande service (works without your teammate's service)
    @Value("${app.commande.verification:false}")
    private boolean verificationActive;

    public PaiementService(PaiementRepository repo,
                           CommandeClient commandeClient,
                           PaiementProducer paiementProducer) {
        this.repo = repo;
        this.commandeClient = commandeClient;
        this.paiementProducer = paiementProducer;
    }

    public Paiement create(PaiementRequest req) {
        if (req.commandeId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "commandeId obligatoire");
        }
        // one payment per commande -> 409
        if (repo.findByCommandeId(req.commandeId()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Un paiement existe deja pour la commande " + req.commandeId());
        }

        Paiement p = new Paiement();
        p.setCommandeId(req.commandeId());

        if (verificationActive) {
            CommandeDto commande;
            try {
                commande = commandeClient.getCommande(req.commandeId());
            } catch (FeignException.NotFound exception) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Commande introuvable: " + req.commandeId(), exception);
            }

            if ("ANNULEE".equals(commande.statut())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Commande annulee");
            }

            // AUTOMATIC: data comes from the Commande service
            p.setClientId(commande.clientId());
            p.setMontant(commande.montantTotal() != null ? commande.montantTotal() : 0);
            if (req.type() != null) {
                p.setType(req.type());
            } else if (commande.modePaiement() != null) {
                p.setType(ModePaiement.valueOf(commande.modePaiement()));
            }
        } else {
            // test mode (no Commande service): use what the user sent
            p.setClientId(req.clientId());
            p.setMontant(req.montant() != null ? req.montant() : 0);
            p.setType(req.type());
        }

        p.setStatut(StatutPaiement.EN_ATTENTE);
        p.setDatePaiement(LocalDateTime.now());
        return repo.save(p);
    }

    // Payment + its commande (one Feign call)
    public CommandeDto getCommandeDuPaiement(String id) {
        Paiement p = getById(id);
        return commandeClient.getCommande(p.getCommandeId());
    }

    public Paiement getById(String id) {
        return repo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Paiement introuvable"));
    }

    public List<Paiement> getAll() {
        return repo.findAll();
    }

    public Paiement getByCommande(Long commandeId) {
        return repo.findByCommandeId(commandeId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Paiement introuvable"));
    }

    public List<Paiement> getByClient(Long clientId) {
        return repo.findByClientId(clientId);
    }

    // only update the fields that are sent (not null)
    public Paiement update(String id, Paiement data) {
        Paiement p = getById(id);
        if (p.getType() == ModePaiement.EN_LIGNE_SIMULE || data.getType() == ModePaiement.EN_LIGNE_SIMULE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Utiliser les actions de paiement en ligne");
        }
        if (data.getMontant() > 0) {
            p.setMontant(data.getMontant());
        }
        if (data.getType() != null) {
            p.setType(data.getType());
        }
        if (data.getStatut() != null && data.getStatut() != p.getStatut()) {
            return decider(p, data.getStatut());
        }
        return repo.save(p);
    }

    public Paiement simuler(String id, Long clientId, String jeton) {
        if (!"test_4242".equals(jeton)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Carte de démonstration invalide");
        }
        Paiement p = getById(id);
        if (!clientId.equals(p.getClientId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Paiement introuvable");
        }
        boolean premiereSoumission = p.getStatut() == StatutPaiement.EN_ATTENTE && p.getCarteMasquee() == null;
        boolean nouvelEssai = p.getStatut() == StatutPaiement.REFUSE && p.getCarteMasquee() != null;
        if (p.getType() != ModePaiement.EN_LIGNE_SIMULE || !(premiereSoumission || nouvelEssai)) {
            throw conflit();
        }
        verifierSimulation(p, clientId);
        boolean verifie = repo.existsByClientIdAndDateVerificationIsNotNull(clientId);
        var statut = verifie ? StatutPaiement.ACCEPTE : StatutPaiement.EN_ATTENTE;
        String carte = "•••• 4242";
        var date = LocalDateTime.now();
        if (repo.soumettreCarte(id, clientId, p.getCommandeId(), p.getMontant(), statut, carte, date) != 1) {
            throw conflit();
        }
        p.setStatut(statut);
        p.setCarteMasquee(carte);
        p.setDatePaiement(date);
        if (verifie) paiementProducer.publierDecision(p);
        return p;
    }

    private void verifierSimulation(Paiement p, Long clientId) {
        CommandeDto commande;
        try {
            commande = commandeClient.getCommande(p.getCommandeId());
        } catch (FeignException.NotFound | FeignException.Forbidden ex) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Commande introuvable", ex);
        } catch (FeignException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Commande indisponible", ex);
        }
        if (commande == null || !clientId.equals(commande.clientId())
                || !p.getCommandeId().equals(commande.id())
                || !"CREEE".equals(commande.statut())
                || !ModePaiement.EN_LIGNE_SIMULE.name().equals(commande.modePaiement())
                || commande.montantTotal() == null || !Double.isFinite(p.getMontant())
                || p.getMontant() < 0 || Double.compare(commande.montantTotal(), p.getMontant()) != 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Commande incompatible avec le paiement");
        }
    }

    private ResponseStatusException conflit() {
        return new ResponseStatusException(HttpStatus.CONFLICT, "Paiement déjà traité ou incompatible");
    }

    public Paiement confirmer(String id) {
        Paiement p = getById(id);
        if (p.getType() == ModePaiement.EN_LIGNE_SIMULE) {
            return examiner(p, StatutPaiement.ACCEPTE);
        }
        return decider(p, StatutPaiement.ACCEPTE);
    }

    public Paiement refuserSimulation(String id) {
        return examiner(getById(id), StatutPaiement.REFUSE);
    }

    private Paiement examiner(Paiement p, StatutPaiement statut) {
        if (p.getType() != ModePaiement.EN_LIGNE_SIMULE || p.getCarteMasquee() == null
                || p.getStatut() != StatutPaiement.EN_ATTENTE || p.getClientId() == null) {
            throw conflit();
        }
        verifierSimulation(p, p.getClientId());
        var verification = statut == StatutPaiement.ACCEPTE ? LocalDateTime.now() : null;
        if (repo.examinerCarte(p.getId(), p.getClientId(), p.getCommandeId(), p.getMontant(), statut, verification) != 1) {
            throw conflit();
        }
        p.setDateVerification(verification);
        p.setStatut(statut);
        paiementProducer.publierDecision(p);
        return p;
    }

    private Paiement decider(Paiement p, StatutPaiement statut) {
        if (p.getStatut() != StatutPaiement.EN_ATTENTE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Deja traite");
        }
        if (statut != StatutPaiement.ACCEPTE && statut != StatutPaiement.REFUSE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Décision invalide");
        }
        p.setStatut(statut);
        Paiement saved = repo.save(p);
        paiementProducer.publierDecision(saved);
        return saved;
    }

    public Paiement ajouterCompensation(String id, Compensation c) {
        Paiement p = getById(id);
        if (p.getCompensation() != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Compensation existe deja");
        }
        if (p.getStatut() != StatutPaiement.ACCEPTE && p.getStatut() != StatutPaiement.PAYE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Paiement non accepté");
        }
        if (c.getMontant() < 0 || c.getMontant() > p.getMontant()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Montant de compensation invalide");
        }
        c.setClientId(p.getClientId());
        if (c.getMontant() == 0) c.setMontant(p.getMontant());
        c.setDateCompensation(LocalDateTime.now());
        p.setCompensation(c);
        p.setStatut(StatutPaiement.REMBOURSE);

        Paiement saved = repo.save(p);

        paiementProducer.publierPaiementRembourse(
                saved.getId(),
                saved.getCommandeId(),
                saved.getClientId(),
                c.getMontant(),
                c.getMotif()
        );

        return saved;
    }

    public void delete(String id) {
        if (repo.deleteByIdAndCompensationIsNullAndDateVerificationIsNull(id) == 0) {
            getById(id);
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Paiement avec compensation ou vérification");
        }
    }
}
