package com.example.livraison.repository;

import com.example.livraison.entity.AssignationEnAttente;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AssignationRepository extends JpaRepository<AssignationEnAttente, Long> {}
