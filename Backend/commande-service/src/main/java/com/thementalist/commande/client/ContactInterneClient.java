package com.thementalist.commande.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

@FeignClient(name = "user-service", contextId = "contact-interne")
public interface ContactInterneClient {
    @GetMapping("/interne/contact/{id}")
    java.util.Map<String, String> contact(@PathVariable("id") Long id, @RequestHeader("X-Cle-Interne") String cle);
}
