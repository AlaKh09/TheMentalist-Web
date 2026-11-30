package tn.zynix.paiement;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@EnableFeignClients
@SpringBootApplication
public class PaiementApplication {

    public static void main(String[] args) {
        SpringApplication.run(PaiementApplication.class, args);
    }

}
