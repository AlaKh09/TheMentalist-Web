package com.example.user_service.health;

import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;

@Component
public class MySQLHealthIndicator implements HealthIndicator {

    private final DataSource dataSource;

    public MySQLHealthIndicator(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Health health() {
        try (Connection connection = dataSource.getConnection()) {

            if (connection.isValid(2)) {
                return Health.up()
                        .withDetail("database", "MySQL is accessible")
                        .build();
            }

            return Health.down()
                    .withDetail("database", "MySQL is not accessible")
                    .build();

        } catch (Exception e) {
            return Health.down()
                    .withDetail("database", "Connection failed")
                    .build();
        }
    }
}