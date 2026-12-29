package com.example.user_service.notifications;

import com.example.user_service.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/User/me/notifications")
public class NotificationController {
    private final UserRepository users;
    private final NotificationStore store;

    public NotificationController(UserRepository users, NotificationStore store) {
        this.users = users;
        this.store = store;
    }

    private long owner(Jwt jwt) {
        if (jwt == null || jwt.getSubject() == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        return users.findByKeycloakId(jwt.getSubject())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND)).getIduser();
    }

    @GetMapping
    public NotificationStore.Inbox liste(@AuthenticationPrincipal Jwt jwt, @RequestParam(required = false) Long avant) {
        return store.liste(owner(jwt), avant == null ? Long.MAX_VALUE : avant);
    }

    @PatchMapping("/{id}/lire")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void lire(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        store.lire(owner(jwt), id);
    }

    @PatchMapping("/lire")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void toutLire(@AuthenticationPrincipal Jwt jwt, @RequestParam long jusquA) {
        store.toutLire(owner(jwt), jusquA);
    }
}
