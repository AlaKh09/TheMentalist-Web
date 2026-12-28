package com.thementalist.portefeuille.controller;

import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.beans.factory.annotation.Value;
import com.thementalist.portefeuille.repository.PortefeuilleRepository;
import java.util.List;
import java.util.Map;

@RestController
public class CaisseInterneController {
    private final PortefeuilleRepository repo;
    private final String cle;

    public CaisseInterneController(PortefeuilleRepository repo,
            @Value("${foodexpress.cle-interne:fx-interne-dev}") String cle) {
        this.repo = repo;
        this.cle = cle;
    }

    @GetMapping("/interne/caisses")
    public List<Map<String, Object>> caisses(@RequestHeader("X-Cle-Interne") String recue) {
        if (!cle.equals(recue)) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        return repo.findAll().stream().map(p -> Map.<String, Object>of(
                "livreurId", p.getLivreurId(),
                "especes", p.getEspeces() == null ? 0.0 : p.getEspeces(),
                "bloque", Boolean.TRUE.equals(p.getBloque()))).toList();
    }
}
