package com.thementalist.portefeuille.client;

import com.thementalist.portefeuille.config.FeignConfig;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * user-service (jeton relayé). L'id attendu est l'iduser du user-service,
 * PAS l'id de l'entité Livreur (voir LivreurClient pour la correspondance).
 */
@FeignClient(name = "${utilisateur.service.name:user-service}", configuration = FeignConfig.class)
public interface UtilisateurClient {
    @GetMapping("${utilisateur.service.path:/api/User/afficheruser}/{id}")
    UtilisateurDto trouverUtilisateur(@PathVariable("id") Long iduser);

    /** Profil de l'utilisateur connecté. */
    @GetMapping("/api/User/me")
    UtilisateurDto moi();
}
