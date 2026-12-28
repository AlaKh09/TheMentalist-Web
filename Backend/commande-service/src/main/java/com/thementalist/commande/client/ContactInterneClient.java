package com.thementalist.commande.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

@FeignClient(name = "contact-interne", url = "${foodexpress.user.url:http://localhost:8081}")
public interface ContactInterneClient {
    @GetMapping("/interne/contact/{id}")
    java.util.Map<String, String> contact(@PathVariable("id") Long id, @RequestHeader("X-Cle-Interne") String cle);
}
