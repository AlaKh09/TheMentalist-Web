package com.example.user_service.repository;

import com.example.user_service.entities.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.example.user_service.entities.StatutDemande;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByKeycloakId(String keycloakId);

    List<User> findByStatutDemandeOrderByDateDemandeAsc(StatutDemande statutDemande);

    long countByStatutDemande(StatutDemande statutDemande);


}