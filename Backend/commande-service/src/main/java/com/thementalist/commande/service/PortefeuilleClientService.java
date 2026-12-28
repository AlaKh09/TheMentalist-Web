package com.thementalist.commande.service;

import com.thementalist.commande.entity.*;
import com.thementalist.commande.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Solde de compensation du client et réductions appliquées aux commandes. */
@Service
@Transactional
public class PortefeuilleClientService {
    private final SoldeClientRepository soldes;
    private final ReductionCommandeRepository reductions;

    public PortefeuilleClientService(SoldeClientRepository soldes, ReductionCommandeRepository reductions) {
        this.soldes = soldes;
        this.reductions = reductions;
    }

    public double solde(Long clientId) {
        return soldes.findById(clientId).map(SoldeClient::getSolde).orElse(0.0);
    }

    public void crediter(Long clientId, double montant) {
        SoldeClient s = soldes.findById(clientId).orElseGet(() -> {
            SoldeClient nouveau = new SoldeClient();
            nouveau.setClientId(clientId);
            return nouveau;
        });
        s.setSolde(arrondir(s.getSolde() + montant));
        soldes.save(s);
    }

    /** Déduit automatiquement le solde d'une nouvelle commande ; le reste est conservé. */
    public void appliquer(Commande commande) {
        double montant = arrondir(Math.min(solde(commande.getClientId()), commande.getMontantTotal()));
        if (montant <= 0) return;
        crediter(commande.getClientId(), -montant);
        ReductionCommande r = new ReductionCommande();
        r.setCommandeId(commande.getId());
        r.setClientId(commande.getClientId());
        r.setMontant(montant);
        reductions.save(r);
    }

    /** Commande annulée : la compensation utilisée est rendue. */
    public void rendre(Long commandeId) {
        reductions.findById(commandeId).ifPresent(r -> {
            crediter(r.getClientId(), r.getMontant());
            reductions.delete(r);
        });
    }

    public double reduction(Long commandeId) {
        return reductions.findById(commandeId).map(ReductionCommande::getMontant).orElse(0.0);
    }

    private static double arrondir(double v) {
        return Math.round(v * 1000) / 1000.0;
    }
}
