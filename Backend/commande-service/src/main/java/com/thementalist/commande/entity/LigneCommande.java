package com.thementalist.commande.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "ligne_commande")
@Getter
@Setter
@NoArgsConstructor
public class LigneCommande {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Lien vers la commande, dans la même base : autorisé. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "commande_id")
    private Commande commande;

    /** Identifiant du produit (service Restaurant) : pas de clé étrangère. */
    @Column(nullable = false)
    private Long produitId;

    /** Nom et prix copiés au moment de la commande. */
    @Column(nullable = false)
    private String nomProduit;

    @Column(nullable = false)
    private Double prixUnitaire;

    @Column(nullable = false)
    private Integer quantite;

    public LigneCommande(Long produitId, String nomProduit, Double prixUnitaire, Integer quantite) {
        this.produitId = produitId;
        this.nomProduit = nomProduit;
        this.prixUnitaire = prixUnitaire;
        this.quantite = quantite;
    }
}