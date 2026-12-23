package com.example.user_service.clients;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

/**
 * API admin de Keycloak avec le compte de service user-service-admin
 * (client_credentials ; droits realm-management view-users / manage-users).
 */
@Component
public class KeycloakAdminClient {

    private final RestClient http = RestClient.create();
    private final String serveur;
    private final String realm;
    private final String clientId;
    private final String secret;

    public KeycloakAdminClient(
            @Value("${keycloak.server-url}") String serveur,
            @Value("${keycloak.realm}") String realm,
            @Value("${keycloak.admin-client-id}") String clientId,
            @Value("${keycloak.admin-client-secret}") String secret) {
        this.serveur = serveur.replaceAll("/+$", "");
        this.realm = realm;
        this.clientId = clientId;
        this.secret = secret;
    }

    /** Ajoute le rôle de realm (CLIENT, RESTAURATEUR, LIVREUR…) à l'utilisateur Keycloak keycloakId. */
    public void attribuerRoleRealm(String keycloakId, String nomRole) {
        try {
            String jeton = jetonService();
            // GET /roles/{nom} exigerait view-realm : on cherche le rôle parmi ceux attribuables à
            // l'utilisateur, ce que permettent view-users / manage-users
            List<Map<String, Object>> disponibles = http.get()
                    .uri(serveur + "/admin/realms/{realm}/users/{id}/role-mappings/realm/available", realm, keycloakId)
                    .headers(h -> h.setBearerAuth(jeton))
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});
            Map<String, Object> roleRep = (disponibles == null ? List.<Map<String, Object>>of() : disponibles).stream()
                    .filter(r -> nomRole.equals(r.get("name")))
                    .findFirst()
                    .orElse(null);
            if (roleRep == null) {
                return; // déjà attribué (absent des rôles disponibles)
            }
            http.post()
                    .uri(serveur + "/admin/realms/{realm}/users/{id}/role-mappings/realm", realm, keycloakId)
                    .headers(h -> h.setBearerAuth(jeton))
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(List.of(Map.of("id", roleRep.get("id"), "name", roleRep.get("name"))))
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "Keycloak : impossible d'attribuer le rôle " + nomRole + " (" + e.getMessage() + ")", e);
        }
    }

    private String jetonService() {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "client_credentials");
        form.add("client_id", clientId);
        form.add("client_secret", secret);
        Map<?, ?> reponse = http.post()
                .uri(serveur + "/realms/{realm}/protocol/openid-connect/token", realm)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(form)
                .retrieve()
                .body(Map.class);
        return (String) reponse.get("access_token");
    }
}
