package tn.zynix.paiement;

import com.mongodb.client.MongoClients;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.repository.support.MongoRepositoryFactory;
import org.springframework.web.server.ResponseStatusException;
import tn.zynix.paiement.Client.CommandeClient;
import tn.zynix.paiement.Client.CommandeDto;
import tn.zynix.paiement.Model.ModePaiement;
import tn.zynix.paiement.Model.Paiement;
import tn.zynix.paiement.Model.StatutPaiement;
import tn.zynix.paiement.Producer.PaiementProducer;
import tn.zynix.paiement.Repository.PaiementRepository;
import tn.zynix.paiement.Service.PaiementService;

import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@EnabledIfEnvironmentVariable(named = "TEST_MONGO_PORT", matches = "[0-9]+")
class VerificationMongoTests {
    @Test
    void validationPersisteParClient() {
        try (var mongo = MongoClients.create("mongodb://127.0.0.1:" + System.getenv("TEST_MONGO_PORT"))) {
            var db = new MongoTemplate(mongo, "validation_" + UUID.randomUUID().toString().replace("-", ""));
            var repo = new MongoRepositoryFactory(db).getRepository(PaiementRepository.class);
            var commandes = mock(CommandeClient.class);
            var events = mock(PaiementProducer.class);
            var service = new PaiementService(repo, commandes, events);
            for (long id = 1; id <= 3; id++) {
                long client = id == 3 ? 8L : 7L;
                when(commandes.getCommande(id)).thenReturn(new CommandeDto(id, client, 1L, 15d, "EN_LIGNE_SIMULE", "CREEE"));
                var p = new Paiement();
                p.setClientId(client);
                p.setCommandeId(id);
                p.setType(ModePaiement.EN_LIGNE_SIMULE);
                p.setStatut(StatutPaiement.EN_ATTENTE);
                p.setMontant(15);
                repo.save(p);
            }
            String first = repo.findByCommandeId(1L).orElseThrow().getId();
            assertThat(service.simuler(first, 7L, "test_4242").getStatut()).isEqualTo(StatutPaiement.EN_ATTENTE);
            verifyNoInteractions(events);
            service.refuserSimulation(first);
            assertThat(service.simuler(first, 7L, "test_4242").getStatut()).isEqualTo(StatutPaiement.EN_ATTENTE);
            service.confirmer(first);
            assertThat(repo.findById(first).orElseThrow().getDateVerification()).isNotNull();
            assertThatThrownBy(() -> service.confirmer(first)).isInstanceOf(ResponseStatusException.class);
            String next = repo.findByCommandeId(2L).orElseThrow().getId();
            String other = repo.findByCommandeId(3L).orElseThrow().getId();
            assertThat(service.simuler(next, 7L, "test_4242").getStatut()).isEqualTo(StatutPaiement.ACCEPTE);
            assertThat(service.simuler(other, 8L, "test_4242").getStatut()).isEqualTo(StatutPaiement.EN_ATTENTE);
            verify(events, times(3)).publierDecision(any());
        }
    }
}
