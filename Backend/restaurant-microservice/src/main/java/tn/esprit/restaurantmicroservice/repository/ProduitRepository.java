package tn.esprit.restaurantmicroservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import tn.esprit.restaurantmicroservice.entity.Produit;

import java.util.List;

@Repository
public interface ProduitRepository extends JpaRepository<Produit, Long> {

    List<Produit> findByRestaurantId(Long restaurantId);

    boolean existsByNomIgnoreCaseAndRestaurantId(String nom, Long restaurantId);

    boolean existsByNomIgnoreCaseAndRestaurantIdAndIdNot(String nom, Long restaurantId, Long id);
}