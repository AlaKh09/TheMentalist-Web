package com.example.user_service.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;


@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "utilisateur")

public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long iduser;
    @Column(name = "nom")
    private String Nom;
    @Column(name = "prenom")
    private String Prenom;
    private String email;
    @Column(name = "mot_de_passe")
    private String password;
    private String telephone;
    @Enumerated(EnumType.STRING)
    private Statut statut;
    @Column(name = "date_inscription")
    private LocalDateTime dateInscription;

    @OneToMany(
            mappedBy = "user",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    private List<Adresse> adresses = new ArrayList<>();

}