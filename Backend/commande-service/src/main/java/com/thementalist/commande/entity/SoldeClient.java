package com.thementalist.commande.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "aide_solde_client")
@Getter @Setter @NoArgsConstructor
public class SoldeClient {
    @Id
    private Long clientId;
    private double solde;
    @Version
    private Long version;
}
