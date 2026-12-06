package com.thementalist.portefeuille.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** Table "transaction_portefeuille" : TRANSACTION est un mot réservé en SQL. */
@Entity
@Table(name = "transaction_portefeuille")
@Getter
@Setter
@NoArgsConstructor
public class Transaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "portefeuille_id", nullable = false)
    private Portefeuille portefeuille;

    /** Identifiant de la livraison (service Livraison) : pas de clé étrangère. Null pour RETRAIT / AJUSTEMENT. */
    private Long livraisonId;

    /** Positif pour un gain, négatif pour un retrait, positif ou négatif pour un ajustement. */
    @Column(nullable = false)
    private Double montant;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TypeTransaction type;

    private String description;

    @Column(nullable = false)
    private LocalDateTime dateTransaction;

    public Transaction(Portefeuille portefeuille, Long livraisonId, Double montant,
                       TypeTransaction type, String description) {
        this.portefeuille = portefeuille;
        this.livraisonId = livraisonId;
        this.montant = montant;
        this.type = type;
        this.description = description;
    }

    @PrePersist
    void avantCreation() {
        if (dateTransaction == null) {
            dateTransaction = LocalDateTime.now();
        }
    }
}
