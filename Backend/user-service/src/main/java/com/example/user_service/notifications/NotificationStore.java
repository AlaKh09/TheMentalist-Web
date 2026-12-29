package com.example.user_service.notifications;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.List;

@Repository
public class NotificationStore {
    private final JdbcTemplate db;

    public NotificationStore(JdbcTemplate db) { this.db = db; }

    public record Item(long id, String type, Long commandeId, String texte, Instant creation, boolean lue) {}
    public record Inbox(List<Item> notifications, long nonLues, boolean suite) {}

    public void ajouter(long user, String eventId, String type, Long commande, String texte) {
        db.update("""
                INSERT INTO notifications (utilisateur_id, evenement, type_evenement, commande_id, texte)
                VALUES (?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE evenement = evenement
                """, user, eventId, type, commande, texte);
    }

    @Transactional(readOnly = true)
    public Inbox liste(long user, long avant) {
        List<Item> items = db.query("""
                SELECT id, type_evenement, commande_id, texte, creation, lue FROM notifications
                WHERE utilisateur_id = ? AND id < ? ORDER BY id DESC LIMIT 21
                """, (row, i) -> new Item(row.getLong("id"), row.getString("type_evenement"),
                row.getObject("commande_id", Long.class), row.getString("texte"),
                row.getTimestamp("creation").toInstant(), row.getBoolean("lue")), user, avant);
        Long total = db.queryForObject("SELECT COUNT(*) FROM notifications WHERE utilisateur_id = ? AND lue = FALSE",
                Long.class, user);
        return new Inbox(items.stream().limit(20).toList(), total, items.size() > 20);
    }

    public void lire(long user, long id) {
        db.update("UPDATE notifications SET lue = TRUE WHERE utilisateur_id = ? AND id = ?", user, id);
    }

    public void toutLire(long user, long jusquA) {
        db.update("UPDATE notifications SET lue = TRUE WHERE utilisateur_id = ? AND id <= ? AND lue = FALSE", user, jusquA);
    }
}
