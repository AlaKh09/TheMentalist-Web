package com.thementalist.commande.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "aide_message")
@Getter @Setter @NoArgsConstructor
public class Message {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long conversationId;
    private String auteur;
    @Column(length = 1000)
    private String texte;
    private LocalDateTime date = LocalDateTime.now();
}
