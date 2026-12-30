
package com.example.livraison;

import com.example.livraison.client.CommandeClient;
import com.example.livraison.client.UserClient;
import com.example.livraison.config.LivraisonRabbitConfig.LivraisonEvent;
import com.example.livraison.config.LivraisonRabbitConfig.LivraisonNotification;
import com.example.livraison.dto.UserResponse;
import com.example.livraison.entity.Livraison;
import com.example.livraison.entity.Livreur;
import com.example.livraison.entity.StatutLivraison;
import com.example.livraison.repository.LivraisonRepository;
import com.example.livraison.repository.LivreurRepository;
import com.example.livraison.service.LivraisonService;

import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class LivraisonWorkflowTests {

    private final LivraisonRepository deliveries =
            mock(LivraisonRepository.class);

    private final LivreurRepository drivers =
            mock(LivreurRepository.class);

    private final ApplicationEventPublisher events =
            mock(ApplicationEventPublisher.class);

    private final CommandeClient orders =
            mock(CommandeClient.class);

    private final UserClient users =
            mock(UserClient.class);

    private final LivraisonService service =
            new LivraisonService(deliveries, drivers, events, orders, users);

    @Test
    void restaurantLookupChecksOrderWithCallerToken() {
        Livraison delivery = new Livraison();
        delivery.setCommandeId(30017L);
        when(deliveries.findById(26L)).thenReturn(Optional.of(delivery));
        when(orders.getDetails(30017L, "Bearer owner")).thenReturn(java.util.Map.of("restaurantId", 3));

        assertSame(delivery, service.getForRestaurant(26L, 3L, "Bearer owner"));
        verify(orders).getDetails(30017L, "Bearer owner");
        verifyNoInteractions(events);
    }

    @Test
    void restaurantLookupRejectsMismatchedRestaurantEvenForAdmin() {
        Livraison delivery = new Livraison();
        delivery.setCommandeId(30017L);
        when(deliveries.findById(26L)).thenReturn(Optional.of(delivery));
        when(orders.getDetails(30017L, "Bearer admin")).thenReturn(java.util.Map.of("restaurantId", 3));

        var error = assertThrows(ResponseStatusException.class,
                () -> service.getForRestaurant(26L, 1L, "Bearer admin"));
        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
    }

    @Test
    void assignmentReservesDriverAndPublishesEvent() {

        Livreur driver = new Livreur();
        driver.setId(4L);
        driver.setDisponible(true);

        when(drivers.findFirstByDisponibleTrueOrderByIdAsc())
                .thenReturn(Optional.of(driver));

        when(deliveries.save(any(Livraison.class))).thenAnswer(invocation -> {
            Livraison delivery = invocation.getArgument(0);
            delivery.setId(1L);
            return delivery;
        });

        Livraison delivery = service.creerLivraison(42L, "Bearer test");

        assertEquals(StatutLivraison.ASSIGNEE, delivery.getStatut());
        assertNotNull(delivery.getDateAffectation());
        assertFalse(driver.isDisponible());

        verify(orders).getDetails(42L, "Bearer test");
        verify(drivers).save(driver);

        verify(events).publishEvent(new LivraisonNotification(
                "livraison.assignee",
                new LivraisonEvent(1L, 42L, 4L, "ASSIGNEE")
        ));
    }

    @Test
    void assignedDeliveryCanBeStartedAndCompleted() {

        // Simulation d'un administrateur
        when(users.getCurrentUser("Bearer test"))
                .thenReturn(new UserResponse(
                        2L, "Admin", "Test", "admin@test.com",
                        "ADMIN", "ACTIF"
                ));

        Livreur driver = new Livreur();
        driver.setId(4L);

        Livraison delivery = new Livraison();
        delivery.setId(1L);
        delivery.setCommandeId(42L);
        delivery.setLivreur(driver);
        delivery.setStatut(StatutLivraison.ASSIGNEE);

        when(deliveries.findById(1L))
                .thenReturn(Optional.of(delivery));

        when(deliveries.save(delivery))
                .thenReturn(delivery);

        assertEquals(
                StatutLivraison.EN_COURS,
                service.demarrerLivraison(1L, "Bearer test").getStatut()
        );

        assertFalse(driver.isDisponible());

        assertEquals(
                StatutLivraison.LIVREE,
                service.terminerLivraison(1L, "Bearer test").getStatut()
        );

        assertNotNull(delivery.getDateLivraison());
        assertTrue(driver.isDisponible());

        verify(drivers).save(driver);

        var published = inOrder(events);

        published.verify(events).publishEvent(new LivraisonNotification(
                "livraison.demarree",
                new LivraisonEvent(1L, 42L, 4L, "EN_COURS")
        ));

        published.verify(events).publishEvent(new LivraisonNotification(
                "livraison.terminee",
                new LivraisonEvent(1L, 42L, 4L, "LIVREE")
        ));
    }

    @Test
    void completingBeforeStartReturnsConflictWithoutPublishing() {

        // Simulation d'un administrateur
        when(users.getCurrentUser("Bearer test"))
                .thenReturn(new UserResponse(
                        2L, "Admin", "Test", "admin@test.com",
                        "ADMIN", "ACTIF"
                ));

        Livraison delivery = new Livraison();
        delivery.setId(1L);
        delivery.setStatut(StatutLivraison.ASSIGNEE);

        when(deliveries.findById(1L))
                .thenReturn(Optional.of(delivery));

        var failure = assertThrows(
                ResponseStatusException.class,
                () -> service.terminerLivraison(1L, "Bearer test")
        );

        assertEquals(HttpStatus.CONFLICT, failure.getStatusCode());

        verify(deliveries, never()).save(any());

        verifyNoInteractions(drivers, events);
    }
}
