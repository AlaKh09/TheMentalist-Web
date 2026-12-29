package com.example.livraison.controller;

import feign.FeignException;
import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;

import static org.springframework.http.HttpStatus.*;

@Hidden
@RestControllerAdvice
public class ApiExceptionHandler {
    @ExceptionHandler(ResponseStatusException.class)
    ProblemDetail metier(ResponseStatusException ex) {
        return ex.getBody();
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail validation(MethodArgumentNotValidException ex) {
        var problem = ProblemDetail.forStatusAndDetail(BAD_REQUEST, "Vérifiez les champs de la requête");
        var erreurs = new LinkedHashMap<String, String>();
        ex.getBindingResult().getFieldErrors().forEach(e -> erreurs.putIfAbsent(e.getField(), e.getDefaultMessage()));
        problem.setProperty("erreurs", erreurs);
        return problem;
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ProblemDetail json() {
        return ProblemDetail.forStatusAndDetail(BAD_REQUEST, "JSON manquant ou invalide. Vérifiez les types et les valeurs autorisées.");
    }

    @ExceptionHandler({HandlerMethodValidationException.class, MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class})
    ProblemDetail parametre() {
        return ProblemDetail.forStatusAndDetail(BAD_REQUEST, "Paramètre invalide ou manquant. Les identifiants doivent être positifs.");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ProblemDetail conflit() {
        return ProblemDetail.forStatusAndDetail(CONFLICT, "Cette fiche existe déjà ou reste liée à d'autres données.");
    }

    @ExceptionHandler(FeignException.class)
    ProblemDetail distant(FeignException ex) {
        HttpStatus statut = switch (ex.status()) {
            case 401 -> UNAUTHORIZED;
            case 403 -> FORBIDDEN;
            case 404 -> NOT_FOUND;
            case 409 -> CONFLICT;
            default -> SERVICE_UNAVAILABLE;
        };
        return ProblemDetail.forStatusAndDetail(statut, statut == SERVICE_UNAVAILABLE
                ? "Un service nécessaire est indisponible" : "Le service appelé a refusé la demande ou la ressource est absente");
    }
}
