package tn.esprit.restaurantmicroservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.restaurantmicroservice.entity.CommandeComptabilisee;

public interface CommandeComptabiliseeRepository extends JpaRepository<CommandeComptabilisee, Long> {}
