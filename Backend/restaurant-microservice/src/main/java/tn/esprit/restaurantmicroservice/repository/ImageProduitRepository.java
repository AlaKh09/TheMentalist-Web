package tn.esprit.restaurantmicroservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.restaurantmicroservice.entity.ImageProduit;

public interface ImageProduitRepository extends JpaRepository<ImageProduit, Long> {}
