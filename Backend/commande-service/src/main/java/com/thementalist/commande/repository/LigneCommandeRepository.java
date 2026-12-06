package com.thementalist.commande.repository;

import com.thementalist.commande.entity.LigneCommande;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface LigneCommandeRepository extends JpaRepository<LigneCommande, Long> {
    Optional<LigneCommande> findByIdAndCommande_Id(Long id, Long commandeId);
}
