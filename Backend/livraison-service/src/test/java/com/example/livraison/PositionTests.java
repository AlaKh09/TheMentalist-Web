package com.example.livraison;

import com.example.livraison.client.InterneClients;
import com.example.livraison.client.UserClient;
import com.example.livraison.controller.PositionController;
import com.example.livraison.controller.PositionController.*;
import com.example.livraison.dto.UserResponse;
import com.example.livraison.entity.*;
import com.example.livraison.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:suivi-test",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "eureka.client.enabled=false",
    "spring.rabbitmq.listener.simple.auto-startup=false"
})
class PositionTests {
    @Autowired PositionController suivi;
    @Autowired LivraisonRepository livraisons;
    @Autowired LivreurRepository livreurs;
    @MockitoBean UserClient users;
    @MockitoBean InterneClients commandes;

    @Test
    void positionPriveePendantLaCourse() {
        var conducteur = new Livreur();
        conducteur.setClientid(7L);
        var livraison = new Livraison();
        livraison.setLivreur(livreurs.save(conducteur));
        livraison.setCommandeId(42L);
        livraison.setStatut(StatutLivraison.EN_COURS);
        livraisons.save(livraison);
        when(users.getCurrentUser("client")).thenReturn(new UserResponse(1L,null,null,null,"CLIENT","ACTIF"));
        when(users.getCurrentUser("livreur")).thenReturn(new UserResponse(7L,null,null,null,"LIVREUR","ACTIF"));
        when(users.getCurrentUser("autre")).thenReturn(new UserResponse(8L,null,null,null,"LIVREUR","ACTIF"));
        when(commandes.trajet(42L)).thenReturn(new InterneClients.TrajetCommande(1L,36.81,10.21,36.82,10.22));
        assertEquals(new Point(36.81,10.21), suivi.lire(42L,"livreur").restaurant());
        assertEquals(new Point(36.82,10.22), suivi.lire(42L,"client").destination());
        when(users.getCurrentUser("tiers")).thenReturn(new UserResponse(17L,null,null,null,"CLIENT","ACTIF"));
        assertThrows(ResponseStatusException.class, () -> suivi.lire(42L,"tiers"));
        Point point = new Point(36.8,10.2);
        var trajet = new Trajet(point,true,List.of(point),10);
        assertThrows(ResponseStatusException.class, () -> suivi.partager(42L,"client",trajet));
        assertThrows(ResponseStatusException.class, () -> suivi.lire(42L,"autre"));
        assertThrows(ResponseStatusException.class, () -> suivi.partager(42L,"autre",trajet));
        var etat = suivi.partager(42L,"livreur",trajet);
        assertEquals(etat.canal(), suivi.lire(42L,"client").canal());
        assertEquals(trajet, suivi.lire(42L,"client").releve().trajet());
        suivi.arreter(42L,"livreur");
        assertNull(suivi.lire(42L,"client").releve());
        suivi.partager(42L,"livreur",trajet);
        var fin = livraisons.findByCommandeId(42L).orElseThrow();
        fin.setStatut(StatutLivraison.LIVREE);
        livraisons.save(fin);
        assertNull(livraisons.findByCommandeId(42L).orElseThrow().lireSuivi());
        assertThrows(ResponseStatusException.class, () -> suivi.partager(42L,"livreur",trajet));
    }
}
