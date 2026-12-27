package com.thementalist.portefeuille.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "portefeuille")
@Getter
@Setter
@NoArgsConstructor
public class Portefeuille {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Identifiant du livreur (service Utilisateur) : pas de clé étrangère. */
    @Column(nullable = false, unique = true)
    private Long livreurId;

    @Column(nullable = false)
    private Double solde = 0.0;

    /** Espèces encaissées par le livreur, à verser à l'application. */
    private Double especes = 0.0;

    private Boolean bloque = false;

    @Column(nullable = false)
    private LocalDateTime dateCreation;

    /** Journal des transactions du portefeuille. */
    @OneToMany(mappedBy = "portefeuille")
    @JsonIgnore
    private List<Transaction> transactions = new ArrayList<>();

    public Portefeuille(Long livreurId) {
        this.livreurId = livreurId;
    }

    @PrePersist
    void avantCreation() {
        if (dateCreation == null) {
            dateCreation = LocalDateTime.now();
        }
        if (solde == null) {
            solde = 0.0;
        }
    }
}
