package tn.zynix.paiement.Repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import tn.zynix.paiement.Model.Compensation;

import java.util.List;
import java.util.Optional;

public interface CompensationRepository extends MongoRepository<Compensation, String> {
    List<Compensation> findByClientId(Long clientId);
    Optional<Compensation> findByIdAndClientId(String id, Long clientId);
}
