package com.GodOfGames.Administrador.exceptions;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(AdminOperationException.class)
    public ResponseEntity<Map<String, Object>> handle(AdminOperationException e) {
        return ResponseEntity.status(e.getStatus()).body(Map.of("status", e.getStatus(), "error", e.getMessage()));
    }
}