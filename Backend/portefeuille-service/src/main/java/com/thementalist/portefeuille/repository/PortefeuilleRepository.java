package com.thementalist.portefeuille.repository;

import com.thementalist.portefeuille.entity.Portefeuille;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PortefeuilleRepository extends JpaRepository<Portefeuille, Long> {
    Optional<Portefeuille> findByLivreurId(Long livreurId);

    boolean existsByLivreurId(Long livreurId);
}
