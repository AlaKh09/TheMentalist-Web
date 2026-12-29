package com.thementalist.commande.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "commande")
@Getter
@Setter
@NoArgsConstructor
public class Commande {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Identifiant du client (service Utilisateur) : pas de clé étrangère. */
    @Column(nullable = false)
    private Long clientId;

    /** Identifiant du restaurant (service Restaurant) : pas de clé étrangère. */
    @Column(nullable = false)
    private Long restaurantId;

    @Column(nullable = false)
    private String adresseLivraison;

    // Instantané du trajet. Les anciennes commandes peuvent ne pas avoir de coordonnées.
    private Double latitudeLivraison;
    private Double longitudeLivraison;
    private Double latitudeRestaurant;
    private Double longitudeRestaurant;

    @Column(nullable = false)
    private Double montantTotal;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ModePaiement modePaiement;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutCommande statut;

    @Column(nullable = false)
    private LocalDateTime dateCreation;

    private LocalDateTime dateLivraison;

    /** Composition : les lignes appartiennent à la commande. */
    @OneToMany(mappedBy = "commande", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<LigneCommande> lignes = new ArrayList<>();

    public void ajouterLigne(LigneCommande ligne) {
        ligne.setCommande(this);
        lignes.add(ligne);
    }

    /** Recalcule le montant total : somme de prixUnitaire * quantite. */
    public void recalculerMontantTotal() {
        BigDecimal total = BigDecimal.ZERO;
        for (LigneCommande ligne : lignes) {
            total = total.add(BigDecimal.valueOf(ligne.getPrixUnitaire())
                    .multiply(BigDecimal.valueOf(ligne.getQuantite())));
        }
        this.montantTotal = total.setScale(3, RoundingMode.HALF_UP).doubleValue();
    }
}
