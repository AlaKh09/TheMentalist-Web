package tn.zynix.paiement.Repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.data.mongodb.repository.Update;
import tn.zynix.paiement.Model.StatutPaiement;
import java.time.LocalDateTime;
import tn.zynix.paiement.Model.Paiement;

import java.util.List;
import java.util.Optional;

public interface PaiementRepository extends MongoRepository<Paiement, String> {
    boolean existsByClientIdAndDateVerificationIsNotNull(Long clientId);

    String SIMULATION = "{'_id': ?0, 'clientId': ?1, 'commandeId': ?2, 'montant': ?3, 'type': 'EN_LIGNE_SIMULE', ";

    @Query(SIMULATION + "'$or': [{'statut': 'EN_ATTENTE', 'carteMasquee': null}, {'statut': 'REFUSE', 'carteMasquee': {$ne: null}}]}")
    @Update("{'$set': {'statut': ?4, 'carteMasquee': ?5, 'datePaiement': ?6}}")
    long soumettreCarte(String id, Long clientId, Long commandeId, double montant,
                        StatutPaiement statut, String carte, LocalDateTime date);

    @Query(SIMULATION + "'statut': 'EN_ATTENTE', 'carteMasquee': {$ne: null}}")
    @Update("{'$set': {'statut': ?4, 'dateVerification': ?5}}")
    long examinerCarte(String id, Long clientId, Long commandeId, double montant,
                       StatutPaiement statut, LocalDateTime verification);

    long deleteByIdAndCompensationIsNullAndDateVerificationIsNull(String id);
    Optional<Paiement> findByCommandeId(Long commandeId);
    List<Paiement> findByClientId(Long clientId);
}
