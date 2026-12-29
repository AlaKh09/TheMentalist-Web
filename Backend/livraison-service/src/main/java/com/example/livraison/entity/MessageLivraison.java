package com.example.livraison.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "message_livraison", indexes = @Index(columnList = "livraison_id,id"))
public class MessageLivraison {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "livraison_id", nullable = false)
    private Long livraisonId;
    @Column(nullable = false)
    private Long clientId;
    @Column(nullable = false)
    private Long utilisateurLivreurId;
    @Column(nullable = false)
    private Long auteurId;
    @Column(nullable = false, length = 1000)
    private String texte;
    @Column(nullable = false)
    private Instant dateEnvoi;

    protected MessageLivraison() {}

    public MessageLivraison(Long livraisonId, Long clientId, Long utilisateurLivreurId, Long auteurId, String texte) {
        this.livraisonId = livraisonId;
        this.clientId = clientId;
        this.utilisateurLivreurId = utilisateurLivreurId;
        this.auteurId = auteurId;
        this.texte = texte;
        this.dateEnvoi = Instant.now();
    }

    public Long getId() { return id; }
    public Long getAuteurId() { return auteurId; }
    public String getTexte() { return texte; }
    public Instant getDateEnvoi() { return dateEnvoi; }
}
