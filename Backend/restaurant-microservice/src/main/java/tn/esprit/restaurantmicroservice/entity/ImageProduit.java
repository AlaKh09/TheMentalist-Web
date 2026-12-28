package tn.esprit.restaurantmicroservice.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "image_produit")
public class ImageProduit {
    @Id
    private Long produitId;
    @Column(length = 1000000)
    private String image;

    protected ImageProduit() {}
    public ImageProduit(Long produitId, String image) { this.produitId = produitId; this.image = image; }
    public String getImage() { return image; }
}
