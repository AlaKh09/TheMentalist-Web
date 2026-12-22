package com.example.livraison;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:livraison-test",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "eureka.client.enabled=false",
        "spring.rabbitmq.listener.simple.auto-startup=false"
})
class LivraisonApplicationTests {

    @Test
    void contextLoads() {
    }

}
