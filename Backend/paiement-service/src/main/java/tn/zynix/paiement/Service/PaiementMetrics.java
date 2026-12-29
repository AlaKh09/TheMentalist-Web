package tn.zynix.paiement.Service;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.bson.Document;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import tn.zynix.paiement.Model.Paiement;
import tn.zynix.paiement.Model.StatutPaiement;

import java.time.Instant;
import java.util.EnumMap;
import java.util.Map;

@Component
@ConditionalOnProperty(name = "paiement.monitoring.password-file")
public class PaiementMetrics {
    private final MongoTemplate mongo;
    private record Snapshot(Map<StatutPaiement, Long> counts, long timestamp) {}
    private volatile Snapshot snapshot = new Snapshot(Map.of(), 0);

    public PaiementMetrics(MongoTemplate mongo, MeterRegistry registry) {
        this.mongo = mongo;
        for (StatutPaiement status : StatutPaiement.values()) {
            Gauge.builder("paiement.transactions", this, m -> m.snapshot.counts().getOrDefault(status, 0L))
                    .tag("statut", status.name())
                    .description("Nombre de paiements par statut dans MongoDB")
                    .register(registry);
        }
        Gauge.builder("paiement.snapshot.timestamp.seconds", this, m -> m.snapshot.timestamp())
                .description("Dernière lecture réussie des paiements").register(registry);
    }

    @Scheduled(fixedDelay = 15000)
    public void refresh() {
        var aggregate = Aggregation.newAggregation(Aggregation.group("statut").count().as("nombre"));
        var results = mongo.aggregate(aggregate, Paiement.class, Document.class);
        var counts = new EnumMap<StatutPaiement, Long>(StatutPaiement.class);
        for (var row : results) {
            if (row.getString("_id") == null) continue;
            var status = StatutPaiement.valueOf(row.getString("_id"));
            counts.put(status, row.get("nombre", Number.class).longValue());
        }
        snapshot = new Snapshot(counts, Instant.now().getEpochSecond());
    }
}
