
package com.example.user_service.clients;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
public class KeycloakAdminClient {

    private final RestClient http = RestClient.create();

    private final String serveur;
    private final String realm;
    private final String clientId;
    private final String secret;

    private static final List<String> ROLES_METIER =
            List.of("CLIENT", "RESTAURATEUR", "LIVREUR", "ADMIN");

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

    // Récupérer les rôles métier actuellement attribués
    public List<String> getRolesMetier(String keycloakId) {

        String jeton = jetonService();

        List<Map<String, Object>> roles = http.get()
                .uri(serveur + "/admin/realms/{realm}/users/{id}/role-mappings/realm",
                        realm, keycloakId)
                .headers(h -> h.setBearerAuth(jeton))
                .retrieve()
                .body(new ParameterizedTypeReference<>() {});

        if (roles == null) {
            return List.of();
        }

        return roles.stream()
                .map(r -> (String) r.get("name"))
                .filter(ROLES_METIER::contains)
                .toList();
    }

    // Modifier le rôle métier d'un utilisateur
    public void modifierRoleRealm(String keycloakId, String nouveauRole) {

        if (!ROLES_METIER.contains(nouveauRole)) {
            throw new IllegalArgumentException("Rôle FoodExpress invalide");
        }

        try {

            // Obtenir le token du client technique
            String jeton = jetonService();

            // Récupérer les rôles actuels
            List<Map<String, Object>> rolesActuels = http.get()
                    .uri(serveur + "/admin/realms/{realm}/users/{id}/role-mappings/realm",
                            realm, keycloakId)
                    .headers(h -> h.setBearerAuth(jeton))
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});

            List<Map<String, Object>> aSupprimer = new ArrayList<>();

            if (rolesActuels != null) {
                for (Map<String, Object> role : rolesActuels) {

                    String nom = (String) role.get("name");

                    if (ROLES_METIER.contains(nom) && !nom.equals(nouveauRole)) {
                        aSupprimer.add(role);
                    }
                }
            }

            // Retirer les anciens rôles métier
            if (!aSupprimer.isEmpty()) {
                http.method(HttpMethod.DELETE)
                        .uri(serveur + "/admin/realms/{realm}/users/{id}/role-mappings/realm",
                                realm, keycloakId)
                        .headers(h -> h.setBearerAuth(jeton))
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(aSupprimer)
                        .retrieve()
                        .toBodilessEntity();
            }

            // Vérifier si le nouveau rôle est déjà attribué
            boolean dejaPresent = rolesActuels != null &&
                    rolesActuels.stream()
                            .anyMatch(r -> nouveauRole.equals(r.get("name")));

            if (!dejaPresent) {

                List<Map<String, Object>> disponibles = http.get()
                        .uri(serveur + "/admin/realms/{realm}/users/{id}/role-mappings/realm/available",
                                realm, keycloakId)
                        .headers(h -> h.setBearerAuth(jeton))
                        .retrieve()
                        .body(new ParameterizedTypeReference<>() {});

                Map<String, Object> roleRep = disponibles == null
                        ? null
                        : disponibles.stream()
                        .filter(r -> nouveauRole.equals(r.get("name")))
                        .findFirst()
                        .orElse(null);

                if (roleRep == null) {
                    throw new IllegalStateException(
                            "Rôle introuvable dans Keycloak : " + nouveauRole);
                }

                http.post()
                        .uri(serveur + "/admin/realms/{realm}/users/{id}/role-mappings/realm",
                                realm, keycloakId)
                        .headers(h -> h.setBearerAuth(jeton))
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(List.of(roleRep))
                        .retrieve()
                        .toBodilessEntity();
            }

        } catch (RestClientException e) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Erreur lors de la modification du rôle dans Keycloak",
                    e
            );
        }
    }

    // Obtenir un token administrateur avec le client technique
    public void activerCompte(String keycloakId, boolean actif) {
        try {
            String jeton = jetonService();
            // On relit le compte complet pour ne perdre aucun champ
            Map<String, Object> compte = http.get()
                    .uri(serveur + "/admin/realms/{realm}/users/{id}", realm, keycloakId)
                    .headers(h -> h.setBearerAuth(jeton))
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});
            compte.put("enabled", actif);
            http.put()
                    .uri(serveur + "/admin/realms/{realm}/users/{id}", realm, keycloakId)
                    .headers(h -> h.setBearerAuth(jeton))
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(compte)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Erreur lors de l'activation du compte dans Keycloak",
                    e
            );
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
    // Supprimer un utilisateur dans Keycloak
    public void supprimerUtilisateur(String keycloakId) {

        try {
            String jeton = jetonService();

            http.delete()
                    .uri(serveur + "/admin/realms/{realm}/users/{id}",
                            realm, keycloakId)
                    .headers(h -> h.setBearerAuth(jeton))
                    .retrieve()
                    .toBodilessEntity();

        } catch (RestClientException e) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Erreur lors de la suppression du compte dans Keycloak",
                    e
            );
        }
    }
}
