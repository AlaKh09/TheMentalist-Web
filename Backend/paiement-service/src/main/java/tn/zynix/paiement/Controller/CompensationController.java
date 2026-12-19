package tn.zynix.paiement.Controller;

import tn.zynix.paiement.DTO.CompensationPatch;
import io.swagger.v3.oas.annotations.tags.Tag;
import tn.zynix.paiement.DTO.CompensationRequest;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.security.core.Authentication;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import tn.zynix.paiement.Model.Compensation;
import tn.zynix.paiement.Service.CompensationService;

import java.util.List;

@Tag(name = "compensation-controller", description = "Le CLIENT consulte ses propres compensations. L’ADMIN peut toutes les consulter, ajouter, modifier et supprimer.")
@RestController
@RequestMapping("/api/paiements/compensations")
@RequiredArgsConstructor
public class CompensationController {

    private final CompensationService compensationService;

    // Ajouter
    @Operation(summary = "Ajouter une compensation")
    @PostMapping("/ajouter")
    @ResponseStatus(HttpStatus.CREATED)
    public Compensation ajouter(@RequestBody CompensationRequest request) {
        return compensationService.ajouter(request);
    }

    // Afficher toutes
    @GetMapping("/all")
    public List<Compensation> getAll(Authentication authentication) {
        return compensationService.getAll(authentication);
    }

    // Rechercher par ID
    @GetMapping("/{id}")
    public Compensation getById(@PathVariable String id, Authentication authentication) {
        return compensationService.getById(id, authentication);
    }

    @Operation(summary = "Remplacer une compensation")
    @PutMapping("/modifier/{id}")
    public Compensation modifier(@PathVariable String id, @RequestBody CompensationRequest request) {
        return compensationService.modifier(id, request);
    }

    @Operation(summary = "Modifier uniquement les champs fournis")
    @PatchMapping("/modifier/{id}")
    public Compensation modifierPartiellement(@PathVariable String id, @RequestBody CompensationPatch patch) {
        return compensationService.modifierPartiellement(id, patch);
    }

    @DeleteMapping("/supprimer/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable String id) {
        compensationService.supprimer(id);
    }
}
