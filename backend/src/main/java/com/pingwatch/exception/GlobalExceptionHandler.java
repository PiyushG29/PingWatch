package com.pingwatch.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import java.time.Instant;
import java.util.*;

@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(ApiError.class)
    public ResponseEntity<?> api(ApiError e, HttpServletRequest req) {
        return body(e.status, e.getMessage(), req, List.of());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<?> validation(MethodArgumentNotValidException e, HttpServletRequest req) {
        var fields = e.getBindingResult().getFieldErrors().stream()
            .map(x -> Map.of("field", x.getField(), "message", Objects.requireNonNullElse(x.getDefaultMessage(), "Invalid value"))).toList();
        return body(400, "Please check the fields", req, fields);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<?> duplicate(DataIntegrityViolationException e, HttpServletRequest req) {
        return body(409, "This change conflicts with existing data", req, List.of());
    }

    private ResponseEntity<?> body(int status, String msg, HttpServletRequest req, List<?> fields) {
        return ResponseEntity.status(status).body(Map.of("timestamp", Instant.now().toString(),
            "status", status, "error", org.springframework.http.HttpStatus.valueOf(status).getReasonPhrase(),
            "message", msg, "path", req.getRequestURI(), "fieldErrors", fields));
    }
}
