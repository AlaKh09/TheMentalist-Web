package tn.zynix.paiement.Model;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
public class Compensation {


    @org.springframework.data.annotation.Id
    private String id;
    private Long clientId;
    private double montant;
    private String motif;
    private LocalDateTime dateCompensation;

    public Compensation(String id, Long clientId, double montant, String motif, LocalDateTime dateCompensation) {
        this.id = id;
        this.clientId = clientId;
        this.montant = montant;
        this.motif = motif;
        this.dateCompensation = dateCompensation;
    }
}
