package com.example.livraison;

import com.example.livraison.client.InterneClients;
import com.example.livraison.entity.AssignationEnAttente;
import com.example.livraison.repository.*;
import com.example.livraison.service.*;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Sort;
import static org.mockito.Mockito.*;

class ConfirmationListenerTests {
    private final AssignationRepository attente = mock(AssignationRepository.class);
    private final LivraisonRepository livraisons = mock(LivraisonRepository.class);
    private final LivraisonService service = mock(LivraisonService.class);
    private final InterneClients clients = mock(InterneClients.class);
    private final ConfirmationListener listener = new ConfirmationListener(attente, livraisons, service, clients, "test");

    @Test void conserveLaDemandeJusquaDisponibilite() {
        listener.recevoir(new ConfirmationListener.Confirmation(13L));
        verify(attente).save(argThat(a -> a.getCommandeId() == 13L));
        when(attente.findAll(any(Sort.class))).thenReturn(List.of(new AssignationEnAttente(13L)));
        when(clients.commande(13L)).thenReturn(Map.of("statut", "CONFIRMEE"));
        when(livraisons.existsByCommandeId(13L)).thenReturn(false, false, false, true);
        listener.affecter();
        verify(attente, never()).deleteById(13L);
        listener.affecter();
        verify(service, times(2)).assignerAutomatiquement(13L, "test", Map.of("statut", "CONFIRMEE"));
        verify(attente).deleteById(13L);
    }

    @Test void ignoreAnnulationEtDoublon() {
        when(attente.findAll(any(Sort.class))).thenReturn(List.of(new AssignationEnAttente(1L), new AssignationEnAttente(2L)));
        when(clients.commande(1L)).thenReturn(Map.of("statut", "ANNULEE"));
        when(livraisons.existsByCommandeId(2L)).thenReturn(true);
        listener.affecter();
        verifyNoInteractions(service);
        verify(attente).deleteById(1L);
        verify(attente).deleteById(2L);
    }
}
