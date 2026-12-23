package com.example.user_service.services;

import com.example.user_service.clients.KeycloakAdminClient;
import com.example.user_service.clients.LivraisonClient;
import com.example.user_service.dto.UserResponse;
import com.example.user_service.dto.ValidationDemandeResponse;
import com.example.user_service.entities.Statut;
import com.example.user_service.entities.StatutDemande;
import com.example.user_service.entities.User;
import com.example.user_service.entities.role;
import com.example.user_service.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

/** Demandes de compte (inscription sans rôle) : liste, validation, refus. ADMIN uniquement. */
@Service
@RequiredArgsConstructor
public class DemandeCompteService {

    private static final Logger log = LoggerFactory.getLogger(DemandeCompteService.class);

    private final UserRepository ur;
    private final KeycloakAdminClient keycloak;
    private final LivraisonClient livraison;

    public List<User> enAttente() {
        return ur.findByStatutDemandeOrderByDateDemandeAsc(StatutDemande.EN_ATTENTE);
    }

    /**
     * Attribue le rôle demandé dans Keycloak, le recopie en base et efface la demande.
     * LIVREUR : crée aussi sa fiche dans livraison-service (clientid = iduser). Un échec de cette
     * étape n'annule pas la validation : il est signalé dans « avertissement ».
     */
    public ValidationDemandeResponse valider(Long id, String jetonAdmin) {
        User u = demandeEnAttente(id);
        role demande = u.getRoleDemande() != null ? u.getRoleDemande() : role.CLIENT;
        if (u.getKeycloakId() == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Profil sans compte Keycloak : rôle non attribuable");
        }
        keycloak.attribuerRoleRealm(u.getKeycloakId(), demande.name());

        u.setRole(demande);
        u.setStatut(Statut.ACTIF);
        u.setRoleDemande(null);
        u.setStatutDemande(null);
        u.setDateDemande(null);
        User enregistre = ur.save(u);

        Long livreurId = null;
        String avertissement = null;
        if (demande == role.LIVREUR) {
            try {
                Map<?, ?> fiche = livraison.creerLivreur(enregistre.getIduser(), jetonAdmin);
                livreurId = fiche != null && fiche.get("id") instanceof Number n ? n.longValue() : null;
                log.info("Fiche livreur {} créée dans livraison-service pour l'utilisateur {}", livreurId, enregistre.getIduser());
            } catch (RestClientException | IllegalStateException e) {
                avertissement = "Rôle LIVREUR attribué, mais la fiche livreur n'a pas pu être créée dans livraison-service : "
                        + e.getMessage();
                log.warn(avertissement);
            }
        }
        return new ValidationDemandeResponse(UserResponse.from(enregistre), livreurId, avertissement);
    }

    /** Refus : compte BLOQUE, demande REFUSEE (le type demandé reste visible). */
    public User refuser(Long id) {
        User u = demandeEnAttente(id);
        u.setStatut(Statut.BLOQUE);
        u.setStatutDemande(StatutDemande.REFUSEE);
        return ur.save(u);
    }

    private User demandeEnAttente(Long id) {
        User u = ur.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Utilisateur introuvable"));
        if (u.getStatutDemande() != StatutDemande.EN_ATTENTE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Aucune demande en attente pour cet utilisateur");
        }
        return u;
    }
}
