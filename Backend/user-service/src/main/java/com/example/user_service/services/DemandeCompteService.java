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
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * Demandes de compte et demandes de changement de rôle.
 */
@Service
@RequiredArgsConstructor
public class DemandeCompteService {

    private static final Logger log =
            LoggerFactory.getLogger(DemandeCompteService.class);

    private final UserRepository ur;
    private final KeycloakAdminClient keycloak;
    private final LivraisonClient livraison;
    private final org.springframework.context.ApplicationEventPublisher events;

    /**
     * Retourner les demandes en attente.
     */
    public List<User> enAttente() {
        return ur.findByStatutDemandeOrderByDateDemandeAsc(
                StatutDemande.EN_ATTENTE
        );
    }

    /**
     * Soumettre une demande de changement de rôle.
     */
    @Transactional
    public User soumettreDemande(User u, role roleDemande) {

        if (u.getRole() == role.ADMIN) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Un administrateur ne peut pas demander un changement de rôle"
            );
        }

        if (roleDemande != role.RESTAURATEUR
                && roleDemande != role.LIVREUR) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Vous pouvez demander uniquement le rôle RESTAURATEUR ou LIVREUR"
            );
        }

        if (u.getStatutDemande() == StatutDemande.EN_ATTENTE) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Vous avez déjà une demande en attente"
            );
        }

        u.setRoleDemande(roleDemande);
        u.setStatutDemande(StatutDemande.EN_ATTENTE);
        u.setDateDemande(LocalDateTime.now());

        return ur.save(u);
    }

    /**
     * Attribuer le rôle demandé dans Keycloak,
     * le recopier en base et effacer la demande.
     *
     * LIVREUR : récupérer sa fiche si elle existe,
     * sinon la créer dans livraison-service.
     */
    @Transactional(rollbackFor = Exception.class)
    public ValidationDemandeResponse valider(Long id, String jetonAdmin) {

        User u = demandeEnAttente(id);

        role demande = u.getRoleDemande() != null
                ? u.getRoleDemande()
                : role.CLIENT;

        if (u.getKeycloakId() == null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Profil sans compte Keycloak : rôle non attribuable"
            );
        }

        // Modifier le rôle dans Keycloak
        keycloak.modifierRoleRealm(u.getKeycloakId(), demande.name());

        // Mettre à jour l'utilisateur dans MySQL
        u.setRole(demande);
        u.setStatut(Statut.ACTIF);
        u.setRoleDemande(null);
        u.setStatutDemande(null);
        u.setDateDemande(null);

        User enregistre = ur.save(u);

        Long livreurId = null;
        String avertissement = null;

        // Récupérer la fiche livreur si elle existe, sinon la créer
        if (demande == role.LIVREUR) {
            try {
                Map<?, ?> fiche = livraison.obtenirOuCreerLivreur(
                        enregistre.getIduser(),
                        jetonAdmin
                );

                livreurId = fiche != null
                        && fiche.get("id") instanceof Number n
                        ? n.longValue()
                        : null;

                log.info(
                        "Fiche livreur {} récupérée ou créée pour l'utilisateur {}",
                        livreurId,
                        enregistre.getIduser()
                );

            } catch (RestClientException | IllegalStateException e) {

                avertissement =
                        "Rôle LIVREUR attribué, mais la fiche livreur n'a pas pu être récupérée ou créée "
                                + "dans livraison-service : " + e.getMessage();

                log.warn(avertissement);
            }
        }

        events.publishEvent(new ValidationPublisher.Validation(enregistre.getIduser(), demande.name(), livreurId));
        return new ValidationDemandeResponse(
                UserResponse.from(enregistre),
                livreurId,
                avertissement
        );
    }

    /**
     * Refuser une demande : compte BLOQUE, demande REFUSEE.
     * Le type de rôle demandé reste visible.
     */
    /**
     * Synchroniser la fiche d'un utilisateur ayant déjà le rôle LIVREUR.
     */
    public Long synchroniserLivreur(Long id, String jetonAdmin) {

        User u = ur.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Utilisateur introuvable"
                ));

        if (u.getRole() != role.LIVREUR) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Cet utilisateur ne possède pas le rôle LIVREUR"
            );
        }

        try {
            Map<?, ?> fiche = livraison.obtenirOuCreerLivreur(
                    u.getIduser(),
                    jetonAdmin
            );

            Long ficheId = fiche != null && fiche.get("id") instanceof Number n
                    ? n.longValue()
                    : null;
            if (ficheId != null) events.publishEvent(new ValidationPublisher.Validation(u.getIduser(), "LIVREUR", ficheId));
            return ficheId;

        } catch (RestClientException | IllegalStateException e) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Impossible de synchroniser la fiche livreur : " + e.getMessage()
            );
        }
    }
    public User refuser(Long id) {

        User u = demandeEnAttente(id);

        // Seul un nouvel inscrit (sans aucun role) est bloque
        role demande = u.getRoleDemande() != null ? u.getRoleDemande() : role.CLIENT;
        if (u.getKeycloakId() != null) {
            keycloak.modifierRoleRealm(u.getKeycloakId(), demande.name());
        }
        // le compte garde le rôle demandé mais reste bloqué jusqu'à activation par l'admin
        u.setRole(demande);
        u.setStatut(Statut.BLOQUE);
        u.setStatutDemande(null);
        u.setRoleDemande(null);

        return ur.save(u);
    }

    /**
     * Vérifier qu'une demande existe et qu'elle est en attente.
     */
    private User demandeEnAttente(Long id) {

        User u = ur.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Utilisateur introuvable"
                ));

        if (u.getStatutDemande() != StatutDemande.EN_ATTENTE) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Aucune demande en attente pour cet utilisateur"
            );
        }

        return u;
    }
}