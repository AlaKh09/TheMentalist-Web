package com.thementalist.commande.exception;

/** Action refusée à l'utilisateur connecté (HTTP 403). */
public class AccesInterditException extends RuntimeException {
    public AccesInterditException(String message) {
        super(message);
    }
}
