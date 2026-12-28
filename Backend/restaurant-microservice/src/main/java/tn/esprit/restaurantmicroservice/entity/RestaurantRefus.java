package tn.esprit.restaurantmicroservice.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "restaurant_refus")
public class RestaurantRefus {
    @Id
    private Long restaurantId;

    protected RestaurantRefus() {}
    public RestaurantRefus(Long restaurantId) { this.restaurantId = restaurantId; }
    public Long getRestaurantId() { return restaurantId; }
}
