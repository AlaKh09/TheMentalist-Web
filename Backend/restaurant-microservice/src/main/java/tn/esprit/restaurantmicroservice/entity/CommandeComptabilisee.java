package tn.esprit.restaurantmicroservice.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
public class CommandeComptabilisee {
    @Id private Long commandeId;

    protected CommandeComptabilisee() {}
    public CommandeComptabilisee(Long commandeId) { this.commandeId = commandeId; }
}
