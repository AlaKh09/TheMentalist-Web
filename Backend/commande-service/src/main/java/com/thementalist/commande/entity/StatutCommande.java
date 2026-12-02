package com.thementalist.commande.entity;

public enum StatutCommande {
    CREEE,
    CONFIRMEE,
    EN_LIVRAISON,
    LIVREE,
    ANNULEE;

    /** Indique si on a le droit de passer de ce statut au statut suivant. */
    public boolean peutPasserA(StatutCommande suivant) {
        return switch (this) {
            case CREEE -> suivant == CONFIRMEE || suivant == ANNULEE;
            case CONFIRMEE -> suivant == EN_LIVRAISON || suivant == LIVREE || suivant == ANNULEE;
            case EN_LIVRAISON -> suivant == LIVREE;
            case LIVREE, ANNULEE -> false;
        };
    }
}