package com.example.livraison.client;

import com.example.livraison.dto.UserResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;

@FeignClient(name = "user-service", url = "${foodexpress.user.url}")
public interface UserClient {

    @GetMapping("/api/User/me")
    UserResponse getCurrentUser(
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization
    );
}