package tn.zynix.paiement;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import tn.zynix.paiement.Model.*;
import tn.zynix.paiement.Repository.PaiementRepository;
import tn.zynix.paiement.Service.*;
import static org.mockito.Mockito.*;

class AnnulationListenerTests {
    @Test void rembourseUniquementLePaiementEnLigneAccepteUneFois() throws Exception {
        var repo = mock(PaiementRepository.class);
        var service = mock(PaiementService.class);
        var listener = new AnnulationListener(repo, service, new ObjectMapper());
        var message = new Message("{\"commandeId\":12}".getBytes());
        Paiement p = new Paiement();
        p.setId("abc");
        p.setStatut(StatutPaiement.ACCEPTE);
        p.setType(ModePaiement.ESPECES);
        when(repo.findByCommandeId(12L)).thenReturn(Optional.of(p));
        listener.annuler(message);
        verifyNoInteractions(service);
        p.setType(ModePaiement.EN_LIGNE_SIMULE);
        listener.annuler(message);
        p.setStatut(StatutPaiement.REMBOURSE);
        listener.annuler(message);
        verify(service, times(1)).ajouterCompensation(eq("abc"), any(Compensation.class));
    }
}
