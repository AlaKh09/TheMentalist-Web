package com.thementalist.commande.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "annulation_commande")
@Getter
@Setter
@NoArgsConstructor
public class AnnulationCommande {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Une commande a au plus une annulation (0..1). */
    @OneToOne(optional = false)
    @JoinColumn(name = "commande_id", nullable = false, unique = true)
    private Commande commande;

    @Column(nullable = false)
    private String motif;

    @Column(nullable = false)
    private LocalDateTime dateAnnulation;

    public AnnulationCommande(Commande commande, String motif) {
        this.commande = commande;
        this.motif = motif;
        this.dateAnnulation = LocalDateTime.now();
    }
}