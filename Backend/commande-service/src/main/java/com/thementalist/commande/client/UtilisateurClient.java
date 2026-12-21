package com.thementalist.commande.client;

import com.thementalist.commande.config.FeignConfig;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "user-service", configuration = FeignConfig.class)
public interface UtilisateurClient {
    @GetMapping("/api/User/afficheruser/{id}")
    UtilisateurDto trouverUtilisateur(@PathVariable("id") Long id);

    /** Profil de l'utilisateur du token relayé (créé par user-service à la 1re connexion). */
    @GetMapping("/api/User/me")
    UtilisateurDto moi();
}
