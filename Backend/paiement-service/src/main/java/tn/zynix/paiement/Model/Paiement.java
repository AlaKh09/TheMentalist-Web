package tn.zynix.paiement.Model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "paiements")
public class Paiement {

    @Id
    private String id;

    private Long commandeId;
    private Long clientId;
    private double montant;
    private ModePaiement type;
    private StatutPaiement statut;
    private LocalDateTime datePaiement;
    private Compensation compensation;
    private String carteMasquee;
    // Seule la validation manuelle d'une carte de démonstration renseigne cette date.
    private LocalDateTime dateVerification;
}