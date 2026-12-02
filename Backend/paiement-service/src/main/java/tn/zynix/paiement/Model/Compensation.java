package tn.zynix.paiement.Model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Compensation {
    private double montant;
    private String motif;
    private LocalDateTime dateCompensation;
}