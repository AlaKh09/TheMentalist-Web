package tn.zynix.paiement.Config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

import java.nio.file.Files;
import java.nio.file.Path;

@Configuration(proxyBeanMethods = false)
@org.springframework.scheduling.annotation.EnableScheduling
@ConditionalOnProperty(name = "paiement.monitoring.password-file")
public class MonitoringConfig {
    @Bean
    @Order(1)
    SecurityFilterChain prometheus(HttpSecurity http,
            @Value("${paiement.monitoring.password-file}") String file) throws Exception {
        String password = Files.readString(Path.of(file)).strip();
        if (password.isBlank()) throw new IllegalStateException("Mot de passe Prometheus vide");
        var encoder = new BCryptPasswordEncoder();
        var account = User.withUsername("prometheus").password(encoder.encode(password)).roles("METRICS").build();
        var provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(new InMemoryUserDetailsManager(account));
        provider.setPasswordEncoder(encoder);
        return http.securityMatcher("/actuator/prometheus")
                .authenticationManager(new ProviderManager(provider))
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(r -> r.anyRequest().hasRole("METRICS"))
                .httpBasic(Customizer.withDefaults())
                .build();
    }
}
