package com.example.livraison.service;

import com.example.livraison.client.UserClient;
import com.example.livraison.dto.LivreurRequest;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import com.example.livraison.dto.LivreurResponse;
import com.example.livraison.entity.*;
import com.example.livraison.repository.LivraisonRepository;
import com.example.livraison.repository.LivreurRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.springframework.http.HttpStatus.*;

@Service
@Transactional(readOnly = true)
public class LivreurService {
    private final LivreurRepository livreurs;
    private final LivraisonRepository livraisons;
    private final LivraisonService service;
    private final UserClient users;

    public LivreurService(LivreurRepository livreurs, LivraisonRepository livraisons,
                          LivraisonService service, UserClient users) {
        this.livreurs = livreurs;
        this.livraisons = livraisons;
        this.service = service;
        this.users = users;
    }

    public List<LivreurResponse> getAllLivreurs() {
        return livreurs.findAll().stream().map(LivreurResponse::from).toList();
    }

    private Livreur trouver(Long id) {
        return livreurs.findById(id).orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Livreur introuvable"));
    }

    public LivreurResponse getLivreurById(Long id, JwtAuthenticationToken utilisateur) {
        if (utilisateur == null || !utilisateur.isAuthenticated()) {
            throw new ResponseStatusException(UNAUTHORIZED);
        }
        var roles = utilisateur.getAuthorities();
        if (roles.stream().anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()))) {
            return LivreurResponse.from(trouver(id));
        }
        if (roles.stream().noneMatch(a -> "ROLE_LIVREUR".equals(a.getAuthority()))) {
            throw new ResponseStatusException(FORBIDDEN);
        }

        // L'identifiant du compte User et celui de la fiche livreur sont distincts.
        var compte = users.getCurrentUser("Bearer " + utilisateur.getToken().getTokenValue());
        if (compte == null || compte.iduser() == null) {
            throw new ResponseStatusException(FORBIDDEN);
        }
        return livreurs.findByClientid(compte.iduser())
                .filter(fiche -> id.equals(fiche.getId()))
                .map(LivreurResponse::from)
                .orElseThrow(() -> new ResponseStatusException(FORBIDDEN, "Accès limité à votre propre fiche"));
    }

    public LivreurResponse getLivreurByClientId(Long clientid) {
        return livreurs.findByClientid(clientid).map(LivreurResponse::from)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Aucune fiche pour ce compte"));
    }

    public LivreurResponse maFiche(String auth) {
        return getLivreurByClientId(users.getCurrentUser(auth).iduser());
    }

    @Transactional
    public LivreurResponse enregistrer(Long id, LivreurRequest demande, String auth) {
        Livreur livreur = id == null ? new Livreur() : trouver(id);
        if (livreurs.findByClientid(demande.clientid()).filter(l -> !l.getId().equals(id)).isPresent()) {
            throw new ResponseStatusException(CONFLICT, "Ce compte possède déjà une fiche livreur");
        }
        if (id != null && !demande.clientid().equals(livreur.getClientid()) && enMission(id)) {
            throw new ResponseStatusException(CONFLICT, "Le livreur a une livraison en cours");
        }
        livreur.setClientid(demande.clientid());
        livreur.setTypeVehicule(demande.typeVehicule());
        livreur.setLatitude(demande.latitude());
        livreur.setLongitude(demande.longitude());
        return sauvegarder(livreur, demande.disponible(), auth);
    }

    @Transactional
    public LivreurResponse changerDisponibilite(StatutDisponibilite statut, String auth) {
        Long userId = users.getCurrentUser(auth).iduser();
        Livreur livreur = livreurs.findByClientid(userId).orElseGet(() -> {
            Livreur nouveau = new Livreur();
            nouveau.setClientid(userId);
            nouveau.setTypeVehicule(TypeVehicule.MOTO);
            return nouveau;
        });
        return sauvegarder(livreur, statut == StatutDisponibilite.DISPONIBLE, auth);
    }

    private boolean enMission(Long id) {
        return livraisons.existsByLivreur_IdAndStatutIn(id,
                List.of(StatutLivraison.ASSIGNEE, StatutLivraison.EN_COURS));
    }

    private LivreurResponse sauvegarder(Livreur livreur, boolean disponible, String auth) {
        if (disponible && livreur.getId() != null) {
            if (enMission(livreur.getId())) {
                throw new ResponseStatusException(CONFLICT, "Terminez d'abord la livraison en cours");
            }
            service.verifierNonBloque(livreur.getId(), auth);
        }
        livreur.setDisponible(disponible);
        return LivreurResponse.from(livreurs.saveAndFlush(livreur));
    }

    @Transactional
    public void deleteLivreur(Long id) {
        livreurs.delete(trouver(id));
        livreurs.flush();
    }
}
