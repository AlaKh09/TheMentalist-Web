package com.thementalist.commande.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "aide_reduction")
@Getter @Setter @NoArgsConstructor
public class ReductionCommande {
    @Id
    private Long commandeId;
    private Long clientId;
    private double montant;
}
