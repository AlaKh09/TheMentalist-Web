package com.thementalist.commande.repository;

import com.thementalist.commande.entity.AnnulationCommande;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AnnulationCommandeRepository extends JpaRepository<AnnulationCommande, Long> {
    void deleteByCommande_Id(Long commandeId);

    Optional<AnnulationCommande> findByCommande_Id(Long commandeId);
}
