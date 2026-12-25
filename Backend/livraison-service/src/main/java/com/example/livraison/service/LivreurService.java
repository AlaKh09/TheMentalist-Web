package com.example.livraison.service;

import com.example.livraison.entity.Livreur;
import com.example.livraison.repository.LivreurRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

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
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Livreur not found with id: " + id
                        ));
    }

    // CREATE
    public Livreur createLivreur(Livreur livreur) {

        // Vérifier si une fiche existe déjà pour cet utilisateur
        if (livreurRepository.findByClientid(livreur.getClientid()).isPresent()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Une fiche livreur existe déjà pour cet utilisateur"
            );
        }

        // Enregistrer le nouveau livreur
        return livreurRepository.save(livreur);
    }

    // UPDATE
    public Livreur updateLivreur(Long id, Livreur updatedLivreur) {

        Livreur livreur = getLivreurById(id);

        livreur.setClientid(updatedLivreur.getClientid());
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
    // GET BY CLIENT ID
    public Optional<Livreur> getLivreurByClientId(Long clientid) {
        return livreurRepository.findByClientid(clientid);
    }
}