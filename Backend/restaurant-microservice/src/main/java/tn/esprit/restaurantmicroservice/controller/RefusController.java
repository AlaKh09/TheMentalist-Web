package tn.esprit.restaurantmicroservice.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.esprit.restaurantmicroservice.entity.RestaurantRefus;
import tn.esprit.restaurantmicroservice.repository.RestaurantRefusRepository;
import java.util.List;

@RestController
public class RefusController {
    private final RestaurantRefusRepository repo;

    public RefusController(RestaurantRefusRepository repo) { this.repo = repo; }

    @GetMapping("/restaurants/refuses")
    public List<Long> refuses() {
        return repo.findAll().stream().map(RestaurantRefus::getRestaurantId).toList();
    }
}
