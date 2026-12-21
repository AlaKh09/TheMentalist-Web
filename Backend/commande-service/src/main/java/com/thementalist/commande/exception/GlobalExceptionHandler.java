package com.thementalist.commande.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(RessourceIntrouvableException.class)
    public ResponseEntity<ErreurResponse> gererRessourceIntrouvable(RessourceIntrouvableException exception) {
        return creerReponse(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    @ExceptionHandler(CommandeInvalideException.class)
    public ResponseEntity<ErreurResponse> gererCommandeInvalide(CommandeInvalideException exception) {
        return creerReponse(HttpStatus.UNPROCESSABLE_ENTITY, exception.getMessage());
    }

    @ExceptionHandler(TransitionInvalideException.class)
    public ResponseEntity<ErreurResponse> gererTransitionInvalide(TransitionInvalideException exception) {
        return creerReponse(HttpStatus.CONFLICT, exception.getMessage());
    }

    @ExceptionHandler(AccesInterditException.class)
    public ResponseEntity<ErreurResponse> gererAccesInterdit(AccesInterditException exception) {
        return creerReponse(HttpStatus.FORBIDDEN, exception.getMessage());
    }

    @ExceptionHandler(ServiceIndisponibleException.class)
    public ResponseEntity<ErreurResponse> gererServiceIndisponible(ServiceIndisponibleException exception) {
        return creerReponse(HttpStatus.SERVICE_UNAVAILABLE, exception.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErreurResponse> gererValidation(MethodArgumentNotValidException exception) {
        String message = exception.getBindingResult().getFieldErrors().stream()
                .map(erreur -> erreur.getField() + ": " + erreur.getDefaultMessage())
                .collect(Collectors.joining(", "));
        return creerReponse(HttpStatus.BAD_REQUEST, message);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErreurResponse> gererRequeteIllisible(HttpMessageNotReadableException exception) {
        return creerReponse(HttpStatus.BAD_REQUEST, "Requête illisible ou valeur enum invalide");
    }

    private ResponseEntity<ErreurResponse> creerReponse(HttpStatus statut, String message) {
        ErreurResponse erreur = new ErreurResponse(
                LocalDateTime.now(),
                statut.value(),
                statut.getReasonPhrase(),
                message
        );
        return ResponseEntity.status(statut).body(erreur);
    }
}
