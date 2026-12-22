package com.thementalist.commande.service;

import com.thementalist.commande.client.RestaurantClient;
import com.thementalist.commande.client.RestaurantDto;
import com.thementalist.commande.client.UtilisateurClient;
import com.thementalist.commande.client.UtilisateurDto;
import com.thementalist.commande.exception.ServiceIndisponibleException;
import feign.FeignException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Utilisateur de la requête HTTP en cours (token Keycloak).
 * Hors requête HTTP (listeners RabbitMQ) : aucun utilisateur, estClient() renvoie false.
 */
@Service
public class UtilisateurCourant {
    private static final String ROLE_CLIENT = "ROLE_CLIENT";
    private static final String ROLE_RESTAURATEUR = "ROLE_RESTAURATEUR";
    private static final String ROLE_ADMIN = "ROLE_ADMIN";

    private final UtilisateurClient utilisateurClient;
    private final RestaurantClient restaurantClient;

    public UtilisateurCourant(UtilisateurClient utilisateurClient, RestaurantClient restaurantClient) {
        this.utilisateurClient = utilisateurClient;
        this.restaurantClient = restaurantClient;
    }

    /** Vrai si le token a le rôle CLIENT et pas le rôle ADMIN. */
    public boolean estClient() {
        Set<String> roles = roles();
        return roles.contains(ROLE_CLIENT) && !roles.contains(ROLE_ADMIN);
    }

    /** Vrai si le token a le rôle RESTAURATEUR et pas le rôle ADMIN. */
    public boolean estRestaurateur() {
        Set<String> roles = roles();
        return roles.contains(ROLE_RESTAURATEUR) && !roles.contains(ROLE_ADMIN);
    }

    /** Ids des restaurants du restaurateur connecté, via GET /restaurants/mes-restaurants (token relayé). */
    public Set<Long> idsRestaurantsConnecte() {
        try {
            return restaurantClient.mesRestaurants().stream()
                    .map(RestaurantDto::id)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toSet());
        } catch (FeignException exception) {
            throw new ServiceIndisponibleException("Le service restaurant est indisponible");
        }
    }

    private Set<String> roles() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return Set.of();
        }
        return authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toSet());
    }

    /** iduser du client connecté, via GET /api/User/me du user-service (token relayé par FeignConfig). */
    public Long idClientConnecte() {
        UtilisateurDto moi;
        try {
            moi = utilisateurClient.moi();
        } catch (FeignException exception) {
            throw new ServiceIndisponibleException("Le service utilisateur est indisponible");
        }
        if (moi == null || moi.iduser() == null) {
            throw new ServiceIndisponibleException("Profil utilisateur introuvable dans le service utilisateur");
        }
        return moi.iduser();
    }
}
