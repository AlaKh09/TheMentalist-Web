package tn.zynix.paiement.Repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import tn.zynix.paiement.Model.Paiement;

import java.util.List;
import java.util.Optional;

public interface PaiementRepository extends MongoRepository<Paiement, String> {
    long deleteByIdAndCompensationIsNull(String id);
    Optional<Paiement> findByCommandeId(Long commandeId);
    List<Paiement> findByClientId(Long clientId);
}
