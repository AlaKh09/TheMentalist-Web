package tn.zynix.paiement.Client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

@FeignClient(name = "user-service", configuration = CommandeClient.BearerRelay.class)
public interface UserClient {
    record Profile(Long iduser) {}

    @GetMapping("/api/User/me")
    Profile currentUser();
}
