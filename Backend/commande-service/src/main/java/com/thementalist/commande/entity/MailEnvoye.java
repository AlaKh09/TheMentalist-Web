package com.thementalist.commande.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "mail_envoye")
public class MailEnvoye {
    @Id
    private Long commandeId;

    protected MailEnvoye() {}
    public MailEnvoye(Long commandeId) { this.commandeId = commandeId; }
}
