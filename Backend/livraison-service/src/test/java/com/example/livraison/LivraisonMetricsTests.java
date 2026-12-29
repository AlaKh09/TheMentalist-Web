package com.example.livraison;

import com.example.livraison.service.LivraisonMetrics;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseBuilder;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseType;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LivraisonMetricsTests {
    @Test void distingueLivreursOccupesEtIndisponibles() {
        var db = new EmbeddedDatabaseBuilder().generateUniqueName(true).setType(EmbeddedDatabaseType.H2).build();
        var registry = new SimpleMeterRegistry();
        try {
            var jdbc = new JdbcTemplate(db);
            jdbc.execute("create table livreur(id bigint, disponible boolean)");
            jdbc.execute("create table livraison(livreur_id bigint, statut varchar(32))");
            jdbc.execute("insert into livreur values (1,false),(2,false),(3,true)");
            jdbc.execute("insert into livraison values (1,'ASSIGNEE'),(1,'EN_COURS'),(2,'LIVREE'),(2,'ANNULEE')");
            var metrics = new LivraisonMetrics(jdbc, registry);
            metrics.refresh();
            assertEquals(1, registry.get("livraison.livrees").gauge().value());
            assertEquals(2, registry.get("livraison.actives").gauge().value());
            assertEquals(1, registry.get("livraison.livreurs.occupes").gauge().value());
            assertEquals(1, registry.get("livraison.livreurs.disponibles").gauge().value());
        } finally {
            registry.close();
            db.shutdown();
        }
    }
}
