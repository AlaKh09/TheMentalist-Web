package com.example.user_service.services;

import com.example.user_service.entities.Adresse;
import java.util.List;
import java.util.Optional;

public interface iAdresse {

    Adresse addAdresse(Adresse adresse);

    List<Adresse> getAllAdresses();

    Optional<Adresse> getAdresseById(Long id);

    Adresse updateAdresse(Adresse adresse);

    void deleteAdresse(Long id);
}