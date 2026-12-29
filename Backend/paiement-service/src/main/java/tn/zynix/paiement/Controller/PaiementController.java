package tn.zynix.paiement.Controller;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import tn.zynix.paiement.Service.ClientAccess;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import tn.zynix.paiement.Model.Compensation;
import tn.zynix.paiement.Model.Paiement;
import tn.zynix.paiement.Service.PaiementService;
import tn.zynix.paiement.DTO.PaiementRequest;

import java.util.List;

@RestController
@RequestMapping("/api/paiements")
public class PaiementController {

    private final PaiementService service;

    private final ClientAccess access;

    public PaiementController(PaiementService service, ClientAccess access) {
        this.access = access;
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Paiement create(@RequestBody PaiementRequest req) {
        return service.create(req);
    }
    @GetMapping
    public List<Paiement> list(@RequestParam(required = false) Long commandeId,
                               @RequestParam(required = false) Long clientId, Authentication authentication) {
        if (commandeId != null) return List.of(access.checkOwner(service.getByCommande(commandeId), authentication));
        if (!access.canReadAll(authentication)) return service.getByClient(access.currentClientId());
        if (clientId != null) return service.getByClient(clientId);
        return service.getAll();
    }

    @GetMapping("/{id}")
    public Paiement get(@PathVariable String id, Authentication authentication) {
        return access.checkOwner(service.getById(id), authentication);
    }

    @PutMapping("/{id}")
    public Paiement update(@PathVariable String id, @RequestBody Paiement p) {
        return service.update(id, p);
    }

    public record CarteTest(String jeton) {}

    @PostMapping("/{id}/refus")
    public Paiement refuser(@PathVariable String id) {
        return service.refuserSimulation(id);
    }

    @PostMapping("/{id}/simulation")
    public Paiement simuler(@PathVariable String id, @RequestBody CarteTest carte) {
        return service.simuler(id, access.currentClientId(), carte.jeton());
    }

    @PostMapping("/{id}/confirmation")
    public Paiement confirmer(@PathVariable String id) {
        return service.confirmer(id);
    }

    @GetMapping("/{id}/compensations")
    public Compensation getCompensation(@PathVariable String id, Authentication authentication) {
        Compensation c = get(id, authentication).getCompensation();
        if (c == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Pas de compensation");
        }
        return c;
    }

    @PostMapping("/{id}/compensations")
    @ResponseStatus(HttpStatus.CREATED)
    public Paiement addCompensation(@PathVariable String id, @RequestBody Compensation c) {
        return service.ajouterCompensation(id, c);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id) {
        service.delete(id);
    }
}
