package tn.zynix.paiement.Service;

import feign.FeignException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tn.zynix.paiement.Client.CommandeClient;
import tn.zynix.paiement.Model.Compensation;
import tn.zynix.paiement.Model.Paiement;
import tn.zynix.paiement.Model.StatutPaiement;
import tn.zynix.paiement.Repository.PaiementRepository;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class PaiementService {

    private final PaiementRepository repo;
    private final CommandeClient commandeClient;

    // false = do not call the Commande service (works without your teammate's service)
    @Value("${app.commande.verification:false}")
    private boolean verificationActive;

    public PaiementService(PaiementRepository repo, CommandeClient commandeClient) {
        this.repo = repo;
        this.commandeClient = commandeClient;
    }

    // Check with the Commande service (through Eureka + Feign) that the order exists
    private void verifierCommande(Long commandeId) {
        if (!verificationActive) {
            return;
        }
        try {
            commandeClient.getCommande(commandeId);
        } catch (FeignException.NotFound e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Commande introuvable: " + commandeId);
        } catch (FeignException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Service Commande indisponible");
        }
    }

    // ignore id, compensation and status sent by Swagger ("string" values)
    public Paiement create(Paiement p) {
        verifierCommande(p.getCommandeId());        // NEW: Feign call
        p.setId(null);                              // MongoDB creates a real id
        p.setCompensation(null);                    // a new payment has no refund
        p.setStatut(StatutPaiement.EN_ATTENTE);
        p.setDatePaiement(LocalDateTime.now());
        return repo.save(p);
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
        if (data.getMontant() > 0) {
            p.setMontant(data.getMontant());
        }
        if (data.getType() != null) {
            p.setType(data.getType());
        }
        if (data.getStatut() != null) {
            p.setStatut(data.getStatut());
        }
        return repo.save(p);
    }

    public Paiement confirmer(String id) {
        Paiement p = getById(id);
        if (p.getStatut() != StatutPaiement.EN_ATTENTE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Deja traite");
        }
        p.setStatut(StatutPaiement.ACCEPTE);
        return repo.save(p);
    }

    public Paiement ajouterCompensation(String id, Compensation c) {
        Paiement p = getById(id);
        if (p.getCompensation() != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Compensation existe deja");
        }
        c.setDateCompensation(LocalDateTime.now());
        p.setCompensation(c);
        p.setStatut(StatutPaiement.REMBOURSE);
        return repo.save(p);
    }

    public void delete(String id) {
        getById(id);
        repo.deleteById(id);
    }
}