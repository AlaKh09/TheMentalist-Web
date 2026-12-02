package com.thementalist.commande.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "utilisateur-service")
public interface UtilisateurClient {
    @GetMapping("/api/utilisateurs/{id}")
    UtilisateurDto trouverUtilisateur(@PathVariable("id") Long id);
}
