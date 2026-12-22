package com.thementalist.portefeuille.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.LocalDateTime;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(RessourceIntrouvableException.class)
    public ResponseEntity<ErreurResponse> gererIntrouvable(RessourceIntrouvableException exception) {
        return creerReponse(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    @ExceptionHandler(AccesInterditException.class)
    public ResponseEntity<ErreurResponse> accesInterdit(AccesInterditException exception) {
        return creerReponse(HttpStatus.FORBIDDEN, exception.getMessage());
    }

    @ExceptionHandler(ConflitException.class)
    public ResponseEntity<ErreurResponse> gererConflit(ConflitException exception) {
        return creerReponse(HttpStatus.CONFLICT, exception.getMessage());
    }

    @ExceptionHandler(ServiceIndisponibleException.class)
    public ResponseEntity<ErreurResponse> gererServiceIndisponible(ServiceIndisponibleException exception) {
        return creerReponse(HttpStatus.SERVICE_UNAVAILABLE, exception.getMessage());
    }

    @ExceptionHandler(RequeteInvalideException.class)
    public ResponseEntity<ErreurResponse> gererRequeteInvalide(RequeteInvalideException exception) {
        return creerReponse(HttpStatus.BAD_REQUEST, exception.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErreurResponse> gererValidation(MethodArgumentNotValidException exception) {
        String message = exception.getBindingResult().getAllErrors().stream()
                .map(erreur -> erreur instanceof FieldError champ
                        ? champ.getField() + ": " + champ.getDefaultMessage()
                        : erreur.getDefaultMessage())
                .collect(Collectors.joining(", "));
        return creerReponse(HttpStatus.BAD_REQUEST, message);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErreurResponse> gererTypeInvalide(MethodArgumentTypeMismatchException exception) {
        return creerReponse(HttpStatus.BAD_REQUEST, "Paramètre invalide : " + exception.getName());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErreurResponse> gererRequeteIllisible(HttpMessageNotReadableException exception) {
        return creerReponse(HttpStatus.BAD_REQUEST, "Requête illisible ou valeur invalide");
    }

    private ResponseEntity<ErreurResponse> creerReponse(HttpStatus statut, String message) {
        return ResponseEntity.status(statut).body(new ErreurResponse(
                LocalDateTime.now(),
                statut.value(),
                statut.getReasonPhrase(),
                message
        ));
    }
}
