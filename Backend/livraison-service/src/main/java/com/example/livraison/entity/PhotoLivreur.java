package com.example.livraison.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "photo_livreur")
public class PhotoLivreur {
    @Id
    private Long livreurId;
    @Column(length = 1000000)
    private String image;

    protected PhotoLivreur() {}
    public PhotoLivreur(Long livreurId, String image) { this.livreurId = livreurId; this.image = image; }
    public String getImage() { return image; }
}
