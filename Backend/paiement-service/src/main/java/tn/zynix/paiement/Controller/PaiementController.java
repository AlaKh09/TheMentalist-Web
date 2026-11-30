package tn.zynix.paiement.Controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import tn.zynix.paiement.Model.Compensation;
import tn.zynix.paiement.Model.Paiement;
import tn.zynix.paiement.Service.PaiementService;

import java.util.List;

@RestController
@RequestMapping("/api/paiements")
public class PaiementController {

    private final PaiementService service;

    public PaiementController(PaiementService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Paiement create(@RequestBody Paiement p) {
        return service.create(p);
    }

    @GetMapping
    public List<Paiement> list(@RequestParam(required = false) Long commandeId,
                               @RequestParam(required = false) Long clientId) {
        if (commandeId != null) return List.of(service.getByCommande(commandeId));
        if (clientId != null) return service.getByClient(clientId);
        return service.getAll();
    }

    @GetMapping("/{id}")
    public Paiement get(@PathVariable String id) {
        return service.getById(id);
    }

    @PutMapping("/{id}")
    public Paiement update(@PathVariable String id, @RequestBody Paiement p) {
        return service.update(id, p);
    }

    @PostMapping("/{id}/confirmation")
    public Paiement confirmer(@PathVariable String id) {
        return service.confirmer(id);
    }

    @GetMapping("/{id}/compensations")
    public Compensation getCompensation(@PathVariable String id) {
        Compensation c = service.getById(id).getCompensation();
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