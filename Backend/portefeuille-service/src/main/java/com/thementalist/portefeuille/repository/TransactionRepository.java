package com.thementalist.portefeuille.repository;

import com.thementalist.portefeuille.entity.Transaction;
import com.thementalist.portefeuille.entity.TypeTransaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {
    List<Transaction> findByPortefeuille_IdOrderByDateTransactionDesc(Long portefeuilleId);

    boolean existsByLivraisonIdAndType(Long livraisonId, TypeTransaction type);

    long countByPortefeuille_Id(Long portefeuilleId);

    Optional<Transaction> findByIdAndPortefeuille_Id(Long id, Long portefeuilleId);

    Optional<Transaction> findFirstByLivraisonIdAndType(Long livraisonId, TypeTransaction type);

    /** Somme des montants d'un type (ex. GAIN_LIVRAISON) pour un portefeuille sur une période. */
    @Query("""
            select coalesce(sum(t.montant), 0.0) from Transaction t
            where t.portefeuille.id = :portefeuilleId
              and t.type = :type
              and t.dateTransaction between :debut and :fin
            """)
    Double sommeParTypeEtPeriode(@Param("portefeuilleId") Long portefeuilleId,
                                 @Param("type") TypeTransaction type,
                                 @Param("debut") LocalDateTime debut,
                                 @Param("fin") LocalDateTime fin);

    /** Nombre de transactions d'un type pour un portefeuille sur une période. */
    @Query("""
            select count(t) from Transaction t
            where t.portefeuille.id = :portefeuilleId
              and t.type = :type
              and t.dateTransaction between :debut and :fin
            """)
    long compterParTypeEtPeriode(@Param("portefeuilleId") Long portefeuilleId,
                                 @Param("type") TypeTransaction type,
                                 @Param("debut") LocalDateTime debut,
                                 @Param("fin") LocalDateTime fin);
}
