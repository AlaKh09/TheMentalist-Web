package tn.zynix.paiement.Service;

import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import tn.zynix.paiement.Client.UserClient;
import tn.zynix.paiement.Model.Paiement;

@Component
@RequiredArgsConstructor
public class ClientAccess {
    private final UserClient userClient;

    public boolean canReadAll(Authentication authentication) {
        return authentication.getAuthorities().stream().anyMatch(a ->
                "ROLE_ADMIN".equals(a.getAuthority()) || "ROLE_SYSTEM".equals(a.getAuthority()));
    }

    public Long currentClientId() {
        UserClient.Profile profile;
        try {
            profile = userClient.currentUser();
        } catch (FeignException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Profil indisponible", ex);
        }
        if (profile == null || profile.iduser() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Identifiant client absent");
        }
        return profile.iduser();
    }

    public Paiement checkOwner(Paiement paiement, Authentication authentication) {
        if (!canReadAll(authentication) && !currentClientId().equals(paiement.getClientId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Paiement introuvable");
        }
        return paiement;
    }
}
