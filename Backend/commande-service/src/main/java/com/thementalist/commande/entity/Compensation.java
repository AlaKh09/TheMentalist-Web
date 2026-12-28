package com.thementalist.commande.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "aide_compensation")
@Getter @Setter @NoArgsConstructor
public class Compensation {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long conversationId;
    private Long clientId;
    @Column(unique = true)
    private Long commandeId;
    private double montant;
    private LocalDateTime date = LocalDateTime.now();
}
