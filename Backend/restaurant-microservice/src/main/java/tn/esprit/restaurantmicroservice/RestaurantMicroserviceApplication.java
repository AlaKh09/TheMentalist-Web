package tn.esprit.restaurantmicroservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableFeignClients(basePackages = "tn.esprit.restaurantmicroservice.client")
public class RestaurantMicroserviceApplication {

    public static void main(String[] args) {
        SpringApplication.run(RestaurantMicroserviceApplication.class, args);
    }

}
