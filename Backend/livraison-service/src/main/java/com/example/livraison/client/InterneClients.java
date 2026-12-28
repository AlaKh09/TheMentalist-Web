package com.example.livraison.client;

import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.beans.factory.annotation.Value;
import java.util.Map;

/** Appels internes (clé partagée) vers user-service et commande-service. */
@Component
public class InterneClients {
    @Value("${foodexpress.cle-interne:fx-interne-dev}")
    private String cle;
    @Value("${foodexpress.user.url:http://localhost:8081}")
    private String userUrl;
    @Value("${foodexpress.commande.url:http://localhost:8083}")
    private String commandeUrl;

    public Map<String, Object> contact(Long userId) {
        return lire(userUrl + "/interne/contact/" + userId);
    }

    public Map<String, Object> commande(Long commandeId) {
        return lire(commandeUrl + "/interne/commandes/" + commandeId);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> lire(String url) {
        return RestClient.create().get().uri(url).header("X-Cle-Interne", cle).retrieve().body(Map.class);
    }
}
