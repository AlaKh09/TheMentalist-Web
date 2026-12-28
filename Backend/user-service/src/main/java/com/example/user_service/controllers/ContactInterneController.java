package com.example.user_service.controllers;

import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.beans.factory.annotation.Value;
import com.example.user_service.repository.UserRepository;
import java.util.Map;

@RestController
public class ContactInterneController {
    private final UserRepository repo;
    private final String cle;

    public ContactInterneController(UserRepository repo,
            @Value("${foodexpress.cle-interne:fx-interne-dev}") String cle) {
        this.repo = repo;
        this.cle = cle;
    }

    @GetMapping("/interne/contact/{id}")
    public Map<String, String> contact(@PathVariable("id") Long id, @RequestHeader("X-Cle-Interne") String recue) {
        if (!cle.equals(recue)) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        var u = repo.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        return Map.of("nom", u.getNom() == null ? "" : u.getNom(),
                "telephone", u.getTelephone() == null ? "" : String.valueOf(u.getTelephone()),
                "email", u.getEmail() == null ? "" : u.getEmail(),
                "prenom", u.getPrenom() == null ? "" : u.getPrenom());
    }
}
