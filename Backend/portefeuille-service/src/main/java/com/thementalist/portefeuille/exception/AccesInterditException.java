package com.thementalist.portefeuille.exception;

/** 403 : le portefeuille demandé n'est pas celui du livreur connecté. */
public class AccesInterditException extends RuntimeException {
    public AccesInterditException(String message) {
        super(message);
    }
}
