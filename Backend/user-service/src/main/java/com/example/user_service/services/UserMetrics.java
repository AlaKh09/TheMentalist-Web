package com.example.user_service.services;

import com.example.user_service.entities.role;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

@Component
@EnableScheduling
public class UserMetrics {
    private final JdbcTemplate jdbc;
    private volatile Snapshot snapshot = new Snapshot(Map.of(), 0);

    private record Snapshot(Map<String, Long> counts, long timestamp) {}

    public UserMetrics(JdbcTemplate jdbc, MeterRegistry registry) {
        this.jdbc = jdbc;
        for (var value : role.values()) {
            Gauge.builder("user.utilisateurs", this, m -> m.count(value.name()))
                    .tag("role", value.name()).register(registry);
        }
        Gauge.builder("user.demandes.attente", this, m -> m.count("EN_ATTENTE")).register(registry);
        Gauge.builder("user.comptes", this, m -> m.count("TOTAL")).register(registry);
        Gauge.builder("user.snapshot.timestamp.seconds", this, m -> m.snapshot.timestamp()).register(registry);
    }

    private double count(String key) {
        Snapshot current = snapshot;
        return current.timestamp() == 0 ? Double.NaN : current.counts().getOrDefault(key, 0L);
    }

    @Scheduled(fixedDelay = 15000)
    public void refresh() {
        Map<String, Long> counts = new HashMap<>();
        // Les demandes sans rôle validé ont un rôle CLIENT provisoire.
        jdbc.query("select role, statut_demande, count(*) from utilisateur group by role, statut_demande", rs -> {
            long total = rs.getLong(3);
            counts.merge("TOTAL", total, Long::sum);
            String demande = rs.getString(2);
            if (demande == null && rs.getString(1) != null) {
                counts.merge(rs.getString(1), total, Long::sum);
            } else if ("EN_ATTENTE".equals(demande)) {
                counts.merge("EN_ATTENTE", total, Long::sum);
            }
        });
        snapshot = new Snapshot(Map.copyOf(counts), System.currentTimeMillis() / 1000);
    }
}
