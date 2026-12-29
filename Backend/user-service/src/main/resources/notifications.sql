CREATE TABLE IF NOT EXISTS notifications (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    utilisateur_id BIGINT NOT NULL,
    evenement VARCHAR(120) NOT NULL UNIQUE,
    type_evenement VARCHAR(48) NOT NULL,
    commande_id BIGINT,
    texte VARCHAR(255) NOT NULL,
    creation TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    lue BOOLEAN NOT NULL DEFAULT FALSE,
    INDEX idx_notifications_liste (utilisateur_id, id),
    INDEX idx_notifications_non_lues (utilisateur_id, lue)
);
