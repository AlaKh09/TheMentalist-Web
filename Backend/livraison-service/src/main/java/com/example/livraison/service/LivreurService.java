package com.example.livraison.service;

import com.example.livraison.entity.Livreur;
import com.example.livraison.repository.LivreurRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class LivreurService {

    private final LivreurRepository livreurRepository;

    public LivreurService(LivreurRepository livreurRepository) {
        this.livreurRepository = livreurRepository;
    }

    // GET ALL
    public List<Livreur> getAllLivreurs() {
        return livreurRepository.findAll();
    }

    // GET BY ID
    public Livreur getLivreurById(Long id) {
        return livreurRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Livreur not found with id: " + id));
    }

    // CREATE
    public Livreur createLivreur(Livreur livreur) {
        return livreurRepository.save(livreur);
    }

    // UPDATE
    public Livreur updateLivreur(Long id, Livreur updatedLivreur) {

        Livreur livreur = getLivreurById(id);

        livreur.setUtilisateurId(updatedLivreur.getUtilisateurId());
        livreur.setTypeVehicule(updatedLivreur.getTypeVehicule());
        livreur.setDisponible(updatedLivreur.isDisponible());
        livreur.setLatitude(updatedLivreur.getLatitude());
        livreur.setLongitude(updatedLivreur.getLongitude());

        return livreurRepository.save(livreur);
    }

    // DELETE
    public void deleteLivreur(Long id) {
        Livreur livreur = getLivreurById(id);
        livreurRepository.delete(livreur);
    }
}