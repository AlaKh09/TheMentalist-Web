package tn.esprit.restaurantmicroservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.restaurantmicroservice.entity.RestaurantRefus;

public interface RestaurantRefusRepository extends JpaRepository<RestaurantRefus, Long> {}
