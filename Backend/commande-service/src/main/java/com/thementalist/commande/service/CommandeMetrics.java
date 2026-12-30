package com.thementalist.commande.service;

import com.thementalist.commande.entity.StatutCommande;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

@Component
public class CommandeMetrics {
    private final JdbcTemplate jdbc;
    private volatile Snapshot snapshot = new Snapshot(Map.of(), 0);

    private record Snapshot(Map<String, Long> counts, long timestamp) {}

    public CommandeMetrics(JdbcTemplate jdbc, MeterRegistry registry) {
        this.jdbc = jdbc;
        for (var value : StatutCommande.values()) {
            Gauge.builder("commande.commandes", this, m -> m.count(value.name()))
                    .tag("statut", value.name()).register(registry);
        }
        Gauge.builder("commande.snapshot.timestamp.seconds", this, m -> m.snapshot.timestamp()).register(registry);
    }

    private double count(String key) {
        Snapshot current = snapshot;
        return current.timestamp() == 0 ? Double.NaN : current.counts().getOrDefault(key, 0L);
    }

    @Scheduled(fixedDelay = 15000)
    public void refresh() {
        Map<String, Long> counts = new HashMap<>();
        jdbc.query("select statut, count(*) from commande group by statut", rs -> {
            counts.put(rs.getString(1), rs.getLong(2));
        });
        snapshot = new Snapshot(Map.copyOf(counts), System.currentTimeMillis() / 1000);
    }
}
