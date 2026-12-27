package com.example.user_service.controllers;
import org.springframework.security.access.prepost.PreAuthorize;
import com.example.user_service.entities.Adresse;
import com.example.user_service.entities.User;
import com.example.user_service.services.iAdresse;
import com.example.user_service.services.iUser;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;
@RestController
@PreAuthorize("hasRole('ADMIN')")
@RequestMapping("/api/Adresse")
@RequiredArgsConstructor
public class AdresseController {

    //private final iUser iUser;
    private final iAdresse iAdresse;

    @PostMapping("/ajouter")
    public Adresse ajouterAdresse(@RequestBody Adresse adresse) {return iAdresse.addAdresse(adresse);}

    @GetMapping("/afficheradressetout")
    public List<Adresse> afficherAdresses() {return iAdresse.getAllAdresses();}

    @GetMapping("/afficheradresse/{id}")
    public Optional<Adresse> afficherAdresseId(@PathVariable Long id) {return iAdresse.getAdresseById(id);}

    @PutMapping("/modifier")
    public Adresse modifierUser(@RequestBody Adresse adresse) {
        return iAdresse.updateAdresse(adresse);
    }

    @DeleteMapping("/supprimer/{id}")
    public void supprimerAdresse(@PathVariable Long id) {iAdresse.deleteAdresse(id);}


}
