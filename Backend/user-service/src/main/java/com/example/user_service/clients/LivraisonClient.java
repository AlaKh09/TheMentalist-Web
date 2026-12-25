
package com.example.user_service.clients;

import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.loadbalancer.LoadBalancerClient;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class LivraisonClient {

    private static final String SERVICE = "livraison-service";

    private final RestClient http = RestClient.create();
    private final LoadBalancerClient loadBalancer;

    public LivraisonClient(LoadBalancerClient loadBalancer) {
        this.loadBalancer = loadBalancer;
    }

    // CRÉER UNE FICHE LIVREUR
    public Map<?, ?> creerLivreur(Long iduser, String jetonAdmin) {

        Map<String, Object> livreur = new LinkedHashMap<>();

        livreur.put("clientid", iduser);
        livreur.put("typeVehicule", "MOTO");
        livreur.put("disponible", true);
        livreur.put("latitude", 36.8065);
        livreur.put("longitude", 10.1815);

        ServiceInstance instance = loadBalancer.choose(SERVICE);

        if (instance == null) {
            throw new IllegalStateException(
                    SERVICE + " introuvable dans Eureka"
            );
        }

        return http.post()
                .uri(instance.getUri() + "/api/livreurs")
                .headers(h -> h.setBearerAuth(jetonAdmin))
                .contentType(MediaType.APPLICATION_JSON)
                .body(livreur)
                .retrieve()
                .body(Map.class);
    }

    // RÉCUPÉRER UNE FICHE LIVREUR PAR ID UTILISATEUR
    public Map<?, ?> getLivreurByClientId(Long iduser, String jetonAdmin) {

        ServiceInstance instance = loadBalancer.choose(SERVICE);

        if (instance == null) {
            throw new IllegalStateException(
                    SERVICE + " introuvable dans Eureka"
            );
        }

        try {
            return http.get()
                    .uri(instance.getUri() + "/api/livreurs/client/" + iduser)
                    .headers(h -> h.setBearerAuth(jetonAdmin))
                    .retrieve()
                    .body(Map.class);

        } catch (Exception e) {
            e.printStackTrace();
            throw e;
        }
    }

    // RÉCUPÉRER LA FICHE SI ELLE EXISTE, SINON LA CRÉER
    public Map<?, ?> obtenirOuCreerLivreur(Long iduser, String jetonAdmin) {

        try {
            return getLivreurByClientId(iduser, jetonAdmin);

        } catch (HttpClientErrorException.NotFound e) {
            return creerLivreur(iduser, jetonAdmin);
        }
    }
}
