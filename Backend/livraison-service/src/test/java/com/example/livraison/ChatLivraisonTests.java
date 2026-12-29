package com.example.livraison;

import com.example.livraison.client.CommandeClient;
import com.example.livraison.client.UserClient;
import com.example.livraison.controller.ChatLivraisonController;
import com.example.livraison.controller.ChatLivraisonController.Envoi;
import com.example.livraison.dto.UserResponse;
import com.example.livraison.entity.*;
import com.example.livraison.repository.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.server.ResponseStatusException;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:chat-test",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "eureka.client.enabled=false",
    "spring.rabbitmq.listener.simple.auto-startup=false"
})
class ChatLivraisonTests {
    @Autowired ChatLivraisonController chat;
    @Autowired LivraisonRepository livraisons;
    @Autowired LivreurRepository livreurs;
    @Autowired MessageLivraisonRepository messages;
    @MockitoBean UserClient users;
    @MockitoBean CommandeClient commandes;
    private Livraison livraison;

    @BeforeEach
    void init() {
        messages.deleteAll();
        livraisons.deleteAll();
        livreurs.deleteAll();
        Livreur livreur = new Livreur();
        livreur.setClientid(7L);
        livraison = new Livraison();
        livraison.setLivreur(livreurs.save(livreur));
        livraison.setCommandeId(42L);
        livraison.setStatut(StatutLivraison.ASSIGNEE);
        livraison = livraisons.save(livraison);
        when(users.getCurrentUser("client")).thenReturn(new UserResponse(1L,null,null,null,"CLIENT","ACTIF"));
        when(users.getCurrentUser("livreur")).thenReturn(new UserResponse(7L,null,null,null,"LIVREUR","ACTIF"));
        when(users.getCurrentUser("autre")).thenReturn(new UserResponse(8L,null,null,null,"LIVREUR","ACTIF"));
        when(commandes.getDetails(eq(42L), anyString())).thenReturn(Map.of("clientId", 1, "statut", "CONFIRMEE"));
    }

    @Test
    void echangeEtHistorique() {
        chat.envoyer(42L, "client", new Envoi("  Porte 2 "));
        var reponse = chat.envoyer(42L, "livreur", new Envoi("Merci"));
        assertEquals("Porte 2", reponse.messages().get(0).texte());
        assertFalse(reponse.messages().get(0).moi());
        assertTrue(reponse.messages().get(1).moi());
        livraison.setStatut(StatutLivraison.LIVREE);
        livraisons.save(livraison);
        var historique = chat.lire(42L, "client");
        assertFalse(historique.ouverte());
        assertTrue(historique.messages().get(0).moi());
        assertEquals(409, assertThrows(ResponseStatusException.class,
                () -> chat.envoyer(42L, "livreur", new Envoi("Après"))).getStatusCode().value());
    }

    @Test
    void refuseLesTiersEtLesMessagesInvalides() {
        assertEquals(403, assertThrows(ResponseStatusException.class,
                () -> chat.lire(42L, "autre")).getStatusCode().value());
        assertEquals(403, assertThrows(ResponseStatusException.class,
                () -> chat.envoyer(42L, "autre", new Envoi("Test"))).getStatusCode().value());
        for (String texte : new String[]{" ", "a".repeat(1001)}) {
            assertEquals(400, assertThrows(ResponseStatusException.class,
                    () -> chat.envoyer(42L, "client", new Envoi(texte))).getStatusCode().value());
        }
        assertEquals(0, messages.count());
    }
}
