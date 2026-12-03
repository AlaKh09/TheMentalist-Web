package com.example.user_service.controllers;
import com.example.user_service.entities.User;
import com.example.user_service.entities.Adresse;
import com.example.user_service.services.iAdresse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.example.user_service.services.iUser;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/User")
@RequiredArgsConstructor
public class UserController {
    private final iUser iUser;
    private final iAdresse iAdresse;

    @PostMapping("/ajouter")
    public User ajouterUser(@RequestBody User user){return iUser.addUser(user);}

    @GetMapping("/afficherusertout")
    public List<User> afficherUsers() {return iUser.getAllUsers();}

    @GetMapping("/afficheruser/{id}")
    public Optional<User> afficherUserId(@PathVariable Long id) {return iUser.getUserById(id);}

    @PutMapping("/modifier")
    public User modifierUser(@RequestBody User user) {
        return iUser.updateUser(user);
    }

    @DeleteMapping("/supprimer/{id}")
    public void supprimerUser(@PathVariable Long id) {iUser.deleteUser(id);}





}
