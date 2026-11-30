package tn.esprit.restaurantmicroservice.entity;

import jakarta.persistence.*;
import tn.esprit.restaurantmicroservice.enums.StatutProduit;

@Entity
@Table(name = "produit")
public class Produit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nom;

    @Column(nullable = false)
    private Integer quantite;

    private String description;

    @Column(nullable = false)
    private Double prix;

    @Column(nullable = false)
    private Boolean disponibilite;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatutProduit statut;

    @Column(name = "nombre_ventes", nullable = false)
    private Integer nombreVentes = 0;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "restaurant_id")
    private Restaurant restaurant;

    public Produit() {
    }

    public Produit(String nom, Integer quantite, String description, Double prix, Boolean disponibilite) {
        this.nom = nom;
        this.quantite = quantite;
        this.description = description;
        this.prix = prix;
        this.disponibilite = disponibilite;
        recalculerStatut();
    }

    public void recalculerStatut() {
        if (this.quantite != null && this.quantite <= 0) {
            this.statut = StatutProduit.RUPTURE_DE_STOCK;
            this.disponibilite = false;
        } else if (Boolean.TRUE.equals(this.disponibilite)) {
            this.statut = StatutProduit.DISPONIBLE;
        } else {
            this.statut = StatutProduit.INDISPONIBLE;
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }

    public Integer getQuantite() { return quantite; }
    public void setQuantite(Integer quantite) {
        this.quantite = quantite;
        recalculerStatut();
    }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Double getPrix() { return prix; }
    public void setPrix(Double prix) { this.prix = prix; }

    public Boolean getDisponibilite() { return disponibilite; }
    public void setDisponibilite(Boolean disponibilite) {
        this.disponibilite = disponibilite;
        recalculerStatut();
    }

    public StatutProduit getStatut() { return statut; }
    public void setStatut(StatutProduit statut) { this.statut = statut; }

    public Integer getNombreVentes() { return nombreVentes; }
    public void setNombreVentes(Integer nombreVentes) { this.nombreVentes = nombreVentes; }

    public Restaurant getRestaurant() { return restaurant; }
    public void setRestaurant(Restaurant restaurant) { this.restaurant = restaurant; }
}