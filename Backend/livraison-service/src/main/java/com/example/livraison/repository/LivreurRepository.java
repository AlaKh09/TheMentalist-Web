package com.example.livraison.repository;

import com.example.livraison.entity.Livreur;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface LivreurRepository extends JpaRepository<Livreur, Long> {

    Optional<Livreur> findFirstByDisponibleTrueOrderByIdAsc();

    Optional<Livreur> findByClientid(Long clientid);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    java.util.List<Livreur> findByDisponibleTrueAndClientidIsNotNullOrderByIdAsc();
}
