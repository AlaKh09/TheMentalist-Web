package tn.zynix.paiement;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.bson.Document;
import org.junit.jupiter.api.Test;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.AggregationResults;
import tn.zynix.paiement.Model.Paiement;
import tn.zynix.paiement.Service.PaiementMetrics;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PaiementMetricsTests {
    @Test void actualiseLesStatutsSansCumulerLesLectures() {
        var mongo = mock(MongoTemplate.class);
        var registry = new SimpleMeterRegistry();
        var metrics = new PaiementMetrics(mongo, registry);
        var rows = List.of(new Document("_id", "ACCEPTE").append("nombre", 3),
                new Document("_id", "REMBOURSE").append("nombre", 2L));
        when(mongo.aggregate(any(Aggregation.class), eq(Paiement.class), eq(Document.class)))
                .thenReturn(new AggregationResults<>(rows, new Document()))
                .thenReturn(new AggregationResults<>(List.of(), new Document()));
        metrics.refresh();
        assertEquals(5, registry.find("paiement.transactions").gauges().size());
        assertEquals(3, registry.get("paiement.transactions").tag("statut", "ACCEPTE").gauge().value());
        assertEquals(2, registry.get("paiement.transactions").tag("statut", "REMBOURSE").gauge().value());
        assertEquals(0, registry.get("paiement.transactions").tag("statut", "REFUSE").gauge().value());
        assertTrue(registry.get("paiement.snapshot.timestamp.seconds").gauge().value() > 0);
        metrics.refresh();
        assertEquals(0, registry.get("paiement.transactions").tag("statut", "ACCEPTE").gauge().value());
    }
}
