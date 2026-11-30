package tn.zynix.paiement.Client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "commande-service")
public interface CommandeClient {

    @GetMapping("/api/commandes/{id}")
    CommandeDto getCommande(@PathVariable("id") Long id);
}