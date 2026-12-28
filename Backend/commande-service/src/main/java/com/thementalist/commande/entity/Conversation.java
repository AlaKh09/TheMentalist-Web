package com.thementalist.commande.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "aide_conversation")
@Getter @Setter @NoArgsConstructor
public class Conversation {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long clientId;
    private Long commandeId;
    private String motif;
    private boolean ouverte = true;
    private boolean compensationDecidee = false;
    private LocalDateTime dateCreation = LocalDateTime.now();
}
