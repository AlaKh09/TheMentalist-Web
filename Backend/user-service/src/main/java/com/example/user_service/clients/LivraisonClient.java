package com.example.user_service.clients;

import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.loadbalancer.LoadBalancerClient;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * livraison-service (via Eureka) : crée la fiche Livreur d'un utilisateur validé LIVREUR.
 * Le jeton de l'admin qui valide est relayé.
 */
@Component
public class LivraisonClient {

    private static final String SERVICE = "livraison-service";

    private final RestClient http = RestClient.create();
    private final LoadBalancerClient loadBalancer;

    public LivraisonClient(LoadBalancerClient loadBalancer) {
        this.loadBalancer = loadBalancer;
    }

    /** POST /api/livreurs avec clientid = iduser ; renvoie la fiche créée (Livreur de livraison-service) */
    public Map<?, ?> creerLivreur(Long iduser, String jetonAdmin) {
        Map<String, Object> livreur = new LinkedHashMap<>();
        livreur.put("clientid", iduser);
        // Valeurs par défaut du formulaire admin du front (modifiables ensuite)
        livreur.put("typeVehicule", "MOTO");
        livreur.put("disponible", true);
        livreur.put("latitude", 36.8065);
        livreur.put("longitude", 10.1815);
        ServiceInstance instance = loadBalancer.choose(SERVICE);
        if (instance == null) {
            throw new IllegalStateException(SERVICE + " introuvable dans Eureka");
        }
        return http.post()
                .uri(instance.getUri() + "/api/livreurs")
                .headers(h -> h.setBearerAuth(jetonAdmin))
                .contentType(MediaType.APPLICATION_JSON)
                .body(livreur)
                .retrieve()
                .body(Map.class);
    }
}
