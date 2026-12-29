package com.example.livraison.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.socket.*;
import org.springframework.web.socket.config.annotation.*;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/** Le socket signale uniquement un changement. Les coordonnées passent par l'API JWT. */
@Configuration(proxyBeanMethods = false)
@EnableWebSocket
public class SuiviSocket extends TextWebSocketHandler implements WebSocketConfigurer {
    private final ConcurrentMap<WebSocketSession, String> clients = new ConcurrentHashMap<>();
    private final ConcurrentMap<Long, String> canaux = new ConcurrentHashMap<>();
    public record Changement(Long commandeId, boolean fin) {}

    public String canal(Long id) {
        return canaux.computeIfAbsent(id, key -> UUID.randomUUID().toString());
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(this, "/ws/suivi");
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        session.setTextMessageSizeLimit(64);
        session.setBinaryMessageSizeLimit(64);
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws IOException {
        String canal = message.getPayload();
        if (!canaux.containsValue(canal)) {
            session.close(CloseStatus.POLICY_VIOLATION);
            return;
        }
        clients.put(session, canal);
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        clients.remove(session);
    }

    @TransactionalEventListener
    public void signaler(Changement changement) {
        String canal = changement.fin() ? canaux.remove(changement.commandeId()) : canaux.get(changement.commandeId());
        if (canal == null) return;
        clients.forEach((session, abonnement) -> {
            if (!canal.equals(abonnement)) return;
            try {
                synchronized (session) {
                    if (session.isOpen()) session.sendMessage(new TextMessage("actualiser"));
                }
            } catch (IOException | IllegalStateException e) {
                clients.remove(session);
            }
        });
    }
}
