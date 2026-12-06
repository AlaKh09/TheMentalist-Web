package com.thementalist.portefeuille.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/** Nom Eureka et chemin configurables (actuellement : user-service, /api/User/afficheruser/{id}). */
@FeignClient(name = "${utilisateur.service.name:user-service}")
public interface UtilisateurClient {
    @GetMapping("${utilisateur.service.path:/api/User/afficheruser}/{id}")
    UtilisateurDto trouverUtilisateur(@PathVariable("id") Long id);
}
