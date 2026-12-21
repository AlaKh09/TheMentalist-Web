package com.thementalist.commande.service;

import com.thementalist.commande.entity.Commande;
import com.thementalist.commande.exception.AccesInterditException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Objects;

/**
 * Un CLIENT n'agit que sur SES commandes. ADMIN, RESTAURATEUR et LIVREUR ne sont pas concernés,
 * ni les listeners RabbitMQ (pas d'utilisateur connecté).
 * Désactivable avec foodexpress.controle-proprietaire=false.
 */
@Service
public class AccesCommandeService {
    private final UtilisateurCourant utilisateurCourant;
    private final boolean actif;

    public AccesCommandeService(
            UtilisateurCourant utilisateurCourant,
            @Value("${foodexpress.controle-proprietaire:true}") boolean actif
    ) {
        this.utilisateurCourant = utilisateurCourant;
        this.actif = actif;
    }

    /** Vrai si les règles s'appliquent à la requête en cours. */
    public boolean controleClient() {
        return actif && utilisateurCourant.estClient();
    }

    /** Création : pour un CLIENT, le clientId du body est remplacé par celui du token. */
    public Long clientIdPourCreation(Long clientIdDemande) {
        return controleClient() ? utilisateurCourant.idClientConnecte() : clientIdDemande;
    }

    /** Liste : un CLIENT ne voit que ses commandes, quel que soit le filtre clientId demandé. */
    public Long clientIdPourListe(Long clientIdDemande) {
        return controleClient() ? utilisateurCourant.idClientConnecte() : clientIdDemande;
    }

    /** 403 si un CLIENT accède à la commande d'un autre client. */
    public void verifierProprietaire(Commande commande) {
        if (controleClient()
                && !Objects.equals(commande.getClientId(), utilisateurCourant.idClientConnecte())) {
            throw new AccesInterditException("Cette commande ne vous appartient pas");
        }
    }
}
