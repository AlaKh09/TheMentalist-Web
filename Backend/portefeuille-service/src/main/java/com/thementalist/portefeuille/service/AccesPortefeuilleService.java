package com.thementalist.portefeuille.service;

import com.thementalist.portefeuille.client.LivreurClient;
import com.thementalist.portefeuille.client.LivreurDto;
import com.thementalist.portefeuille.client.UtilisateurClient;
import com.thementalist.portefeuille.client.UtilisateurDto;
import com.thementalist.portefeuille.dto.PortefeuilleResponse;
import com.thementalist.portefeuille.exception.AccesInterditException;
import com.thementalist.portefeuille.exception.ServiceIndisponibleException;
import feign.FeignException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Un LIVREUR ne voit et ne retire que sur SON portefeuille ; ADMIN : tout.
 * Son livreurId : iduser (user-service GET /api/User/me), puis le Livreur dont clientid = iduser
 * (livraison-service GET /api/livreurs). Jeton relayé par FeignConfig.
 * Si aucun livreur n'a de clientid (non renvoyé par livraison-service), le livreur n'est pas
 * bloqué : avertissement dans les logs. Désactivable avec portefeuille.controle-proprietaire=false.
 * Les listeners RabbitMQ (pas d'utilisateur connecté) ne passent pas par ici.
 */
@Service
public class AccesPortefeuilleService {
    private static final Logger log = LoggerFactory.getLogger(AccesPortefeuilleService.class);

    private final UtilisateurClient utilisateurClient;
    private final LivreurClient livreurClient;
    private final boolean actif;

    public AccesPortefeuilleService(
            UtilisateurClient utilisateurClient,
            LivreurClient livreurClient,
            @Value("${portefeuille.controle-proprietaire:true}") boolean actif
    ) {
        this.utilisateurClient = utilisateurClient;
        this.livreurClient = livreurClient;
        this.actif = actif;
    }

    /** 403 si un LIVREUR demande un autre portefeuille que le sien. */
    public void verifier(Long livreurId) {
        livreurAutorise().ifPresent(sien -> {
            if (!Objects.equals(sien, livreurId)) {
                throw new AccesInterditException("Ce portefeuille n'est pas le vôtre");
            }
        });
    }

    /** Liste : un LIVREUR ne reçoit que son portefeuille. */
    public List<PortefeuilleResponse> filtrer(List<PortefeuilleResponse> portefeuilles) {
        return livreurAutorise()
                .map(sien -> portefeuilles.stream().filter(p -> Objects.equals(p.livreurId(), sien)).toList())
                .orElse(portefeuilles);
    }

    /**
     * livreurId du LIVREUR connecté, ou vide si aucun filtre ne s'applique
     * (ADMIN, contrôle désactivé, ou clientid jamais renseigné côté livraison-service).
     */
    private Optional<Long> livreurAutorise() {
        if (!actif || !estLivreurSansAdmin()) {
            return Optional.empty();
        }
        UtilisateurDto moi;
        List<LivreurDto> livreurs;
        try {
            moi = utilisateurClient.moi();
            livreurs = livreurClient.lister();
        } catch (FeignException exception) {
            throw new ServiceIndisponibleException("Service utilisateur ou livraison indisponible");
        }
        if (moi == null || moi.id() == null) {
            throw new ServiceIndisponibleException("Profil utilisateur introuvable dans le service utilisateur");
        }
        if (livreurs.stream().noneMatch(l -> l.clientid() != null)) {
            log.warn("Contrôle du portefeuille impossible pour l'utilisateur {} : aucun livreur n'a de clientid "
                    + "dans livraison-service (champ non renvoyé). Accès non filtré.", moi.id());
            return Optional.empty();
        }
        return livreurs.stream()
                .filter(l -> Objects.equals(l.clientid(), moi.id()))
                .map(LivreurDto::id)
                .findFirst()
                .or(() -> {
                    throw new AccesInterditException("Aucun livreur n'est associé à votre compte");
                });
    }

    private static boolean estLivreurSansAdmin() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) {
            return false;
        }
        List<String> roles = authentication.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList();
        return roles.contains("ROLE_LIVREUR") && !roles.contains("ROLE_ADMIN");
    }
}
