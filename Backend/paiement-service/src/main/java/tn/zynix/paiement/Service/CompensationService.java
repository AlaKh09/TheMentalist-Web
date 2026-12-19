package tn.zynix.paiement.Service;

import tn.zynix.paiement.DTO.CompensationRequest;
import tn.zynix.paiement.DTO.CompensationPatch;
import org.springframework.security.core.Authentication;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import tn.zynix.paiement.Model.Compensation;
import tn.zynix.paiement.Repository.CompensationRepository;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CompensationService {

    private final CompensationRepository compensationRepository;
    private final ClientAccess access;

    private void validate(CompensationRequest request) {
        if (!Double.isFinite(request.montant()) || request.montant() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Montant positif obligatoire");
        }
        Long clientId = request.clientId();
        if (clientId == null || clientId <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Client obligatoire");
        }
    }

    public Compensation ajouter(CompensationRequest request) {
        validate(request);
        return compensationRepository.insert(new Compensation(null, request.clientId(),
                request.montant(), request.motif(), LocalDateTime.now()));
    }

    public List<Compensation> getAll(Authentication authentication) {
        return access.canReadAll(authentication) ? compensationRepository.findAll()
                : compensationRepository.findByClientId(access.currentClientId());
    }

    public Compensation getById(String id, Authentication authentication) {
        if (access.canReadAll(authentication)) return getById(id);
        return compensationRepository.findByIdAndClientId(id, access.currentClientId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Compensation introuvable"));
    }

    private Compensation getById(String id) {
        return compensationRepository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Compensation introuvable"));
    }

    public Compensation modifier(String id, CompensationRequest request) {
        return saveChanges(getById(id), request);
    }

    public Compensation modifierPartiellement(String id, CompensationPatch patch) {
        if (patch.clientId() == null && patch.montant() == null && patch.motif() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Aucun champ fourni");
        }
        Compensation c = getById(id);
        return saveChanges(c, new CompensationRequest(
                patch.clientId() == null ? c.getClientId() : patch.clientId(),
                patch.montant() == null ? c.getMontant() : patch.montant(),
                patch.motif() == null ? c.getMotif() : patch.motif()));
    }

    private Compensation saveChanges(Compensation c, CompensationRequest request) {
        validate(request);
        c.setClientId(request.clientId());
        c.setMontant(request.montant());
        c.setMotif(request.motif());
        return compensationRepository.save(c);
    }

    public void supprimer(String id) {
        compensationRepository.delete(getById(id));
    }
}
