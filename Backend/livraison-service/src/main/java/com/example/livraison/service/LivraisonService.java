
package com.example.livraison.service;

import com.example.livraison.entity.Livreur;
import com.example.livraison.entity.Livraison;
import com.example.livraison.entity.StatutLivraison;
import com.example.livraison.repository.LivreurRepository;
import com.example.livraison.repository.LivraisonRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class LivraisonService {

    private final LivraisonRepository livraisonRepository;
    private final LivreurRepository livreurRepository;

    public LivraisonService(
            LivraisonRepository livraisonRepository,
            LivreurRepository livreurRepository) {
        this.livraisonRepository = livraisonRepository;
        this.livreurRepository = livreurRepository;
    }

    public List<Livraison> getAllLivraisons() {
        return livraisonRepository.findAll();
    }

    public Livraison getLivraisonById(Long id) {
        return livraisonRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Livraison not found: " + id));
    }

    @Transactional
    public Livraison creerLivraison(Long commandeId) {

        if (livraisonRepository.existsByCommandeId(commandeId)) {
            throw new RuntimeException(
                    "A delivery already exists for commande: " + commandeId);
        }

        Livreur livreur = livreurRepository
                .findFirstByDisponibleTrueOrderByIdAsc()
                .orElseThrow(() ->
                        new RuntimeException("No available livreur"));

        Livraison livraison = new Livraison();

        livraison.setCommandeId(commandeId);
        livraison.setLivreur(livreur);
        livraison.setStatut(StatutLivraison.ASSIGNEE);
        livraison.setDateAffectation(LocalDateTime.now());

        livreur.setDisponible(false);

        livreurRepository.save(livreur);

        return livraisonRepository.save(livraison);
    }

    @Transactional
    public Livraison terminerLivraison(Long id) {

        Livraison livraison = getLivraisonById(id);

        if (livraison.getStatut() != StatutLivraison.EN_COURS) {
            throw new RuntimeException(
                    "Only deliveries in progress can be completed");
        }

        livraison.setStatut(StatutLivraison.LIVREE);
        livraison.setDateLivraison(LocalDateTime.now());

        Livreur livreur = livraison.getLivreur();
        livreur.setDisponible(true);

        livreurRepository.save(livreur);

        return livraisonRepository.save(livraison);
    }

}
