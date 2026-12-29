package tn.esprit.restaurantmicroservice.repository;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import tn.esprit.restaurantmicroservice.entity.Produit;

import java.util.List;

@Repository
public interface ProduitRepository extends JpaRepository<Produit, Long> {

    List<Produit> findByRestaurantId(Long restaurantId);

    boolean existsByNomIgnoreCaseAndRestaurantId(String nom, Long restaurantId);

    boolean existsByNomIgnoreCaseAndRestaurantIdAndIdNot(String nom, Long restaurantId, Long id);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update Produit p set p.quantite = p.quantite - :q where p.id = :id and p.quantite >= :q")
    int retirerStock(@Param("id") Long id, @Param("q") int q);

    @Modifying
    @Query("update Produit p set p.nombreVentes = p.nombreVentes + :q where p.id = :id and p.restaurant.id = :restaurant")
    int compter(@Param("id") Long id, @Param("restaurant") Long restaurant, @Param("q") int q);
}
