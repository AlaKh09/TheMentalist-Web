package com.example.livraison.service;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class LivraisonMetrics {
    private final JdbcTemplate jdbc;
    private volatile Snapshot snapshot = new Snapshot(Double.NaN, Double.NaN, Double.NaN, Double.NaN, 0);

    record Snapshot(double livrees, double actives, double disponibles, double occupes, long timestamp) {}

    public LivraisonMetrics(JdbcTemplate jdbc, MeterRegistry registry) {
        this.jdbc = jdbc;
        Gauge.builder("livraison.livrees", this, m -> m.snapshot.livrees()).register(registry);
        Gauge.builder("livraison.actives", this, m -> m.snapshot.actives()).register(registry);
        Gauge.builder("livraison.livreurs.disponibles", this, m -> m.snapshot.disponibles()).register(registry);
        Gauge.builder("livraison.livreurs.occupes", this, m -> m.snapshot.occupes()).register(registry);
        Gauge.builder("livraison.snapshot.timestamp.seconds", this, m -> m.snapshot.timestamp()).register(registry);
    }

    // Une lecture agrégée par intervalle, sans identifiant de client ou de commande.
    @Scheduled(fixedDelay = 15000)
    public void refresh() {
        snapshot = jdbc.queryForObject("""
                select count(case when statut = 'LIVREE' then 1 end),
                       count(case when statut in ('ASSIGNEE','EN_COURS') then 1 end),
                       (select count(*) from livreur where disponible = true),
                       count(distinct case when statut in ('ASSIGNEE','EN_COURS') then livreur_id end)
                from livraison
                """, (rs, row) -> new Snapshot(rs.getLong(1), rs.getLong(2), rs.getLong(3),
                rs.getLong(4), System.currentTimeMillis() / 1000));
    }
}
