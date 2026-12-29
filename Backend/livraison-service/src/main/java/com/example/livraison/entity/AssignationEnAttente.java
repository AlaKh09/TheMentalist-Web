package com.example.livraison.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
public class AssignationEnAttente {
    @Id private Long commandeId;

    protected AssignationEnAttente() {}
    public AssignationEnAttente(Long commandeId) { this.commandeId = commandeId; }
    public Long getCommandeId() { return commandeId; }
}
