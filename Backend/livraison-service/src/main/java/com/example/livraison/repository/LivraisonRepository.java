
package com.example.livraison.repository;

import com.example.livraison.entity.Livraison;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface LivraisonRepository extends JpaRepository<Livraison, Long> {

    boolean existsByCommandeId(Long commandeId);

    Optional<Livraison> findByCommandeId(Long commandeId);
}
