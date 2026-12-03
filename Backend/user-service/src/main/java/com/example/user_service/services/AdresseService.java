package com.example.user_service.services;

import com.example.user_service.entities.Adresse;
import com.example.user_service.repository.AdresseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class AdresseService implements iAdresse {

    private final AdresseRepository ar;

    @Override
    public Adresse addAdresse(Adresse adresse) {return ar.save(adresse);}

    @Override
    public List<Adresse> getAllAdresses() {return ar.findAll();}

    @Override
    public Optional<Adresse> getAdresseById(Long id) {return ar.findById(id);}

    @Override
    public Adresse updateAdresse(Adresse adresse) {return ar.save(adresse);}

    @Override
    public void deleteAdresse(Long id) {ar.deleteById(id);}
}