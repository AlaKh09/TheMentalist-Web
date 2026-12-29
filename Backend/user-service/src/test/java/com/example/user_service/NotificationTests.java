package com.example.user_service;

import com.example.user_service.notifications.NotificationController;
import com.example.user_service.notifications.NotificationListener;
import com.example.user_service.notifications.NotificationStore;
import com.example.user_service.entities.User;
import com.example.user_service.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.security.oauth2.jwt.Jwt;
import tools.jackson.databind.json.JsonMapper;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import static org.mockito.Mockito.*;

class NotificationTests {
    private final NotificationStore store = mock(NotificationStore.class);
    private final NotificationListener listener = new NotificationListener(store, JsonMapper.builder().build());

    private void deliver(String key, String body) {
        Message message = new Message(body.getBytes(StandardCharsets.UTF_8));
        message.getMessageProperties().setReceivedRoutingKey(key);
        listener.recevoir(message);
    }

    @Test void separatesRecipients() {
        String json = """
                {"clientId":6,"commandeId":20,"livraisonId":4,"livreurUserId":7,"livreurId":1}
                """;
        deliver("livraison.terminee", json);
        deliver("portefeuille.bloque", json);
        verify(store).ajouter(eq(6L), eq("livraison.terminee:4"), anyString(), eq(20L), contains("livrée"));
        verify(store).ajouter(eq(7L), eq("portefeuille.bloque:4"), anyString(), isNull(), contains("plafond"));
    }

    @Test void noFallbackToDriverOrOrderId() {
        deliver("livraison.assignee", "{\"livreurId\":5,\"commandeId\":4}");
        verifyNoInteractions(store);
    }

    @Test void readsAlwaysUseSubject() {
        var users = mock(UserRepository.class);
        var user = new User();
        user.setIduser(6L);
        when(users.findByKeycloakId("client")).thenReturn(Optional.of(user));
        var jwt = Jwt.withTokenValue("test").header("alg","RS256").subject("client").build();
        var controller = new NotificationController(users, store);
        controller.liste(jwt, null);
        controller.lire(jwt, 44);
        controller.toutLire(jwt, 45);
        verify(store).liste(6L, Long.MAX_VALUE);
        verify(store).lire(6L, 44);
        verify(store).toutLire(6L, 45);
    }
}
