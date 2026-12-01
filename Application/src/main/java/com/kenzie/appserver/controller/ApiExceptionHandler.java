package com.kenzie.appserver.controller;

import com.kenzie.capstone.service.client.ApiGatewayException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;
import java.util.stream.Collectors;

/**
 * Turns errors into JSON bodies with a clear message and the right status code.
 */
@RestControllerAdvice
public class ApiExceptionHandler {
    private static final Logger LOG = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> invalidBody(MethodArgumentNotValidException e) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getDefaultMessage())
                .sorted()
                .collect(Collectors.joining("; "));
        return body(HttpStatus.BAD_REQUEST, "invalid_request", message);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> unreadableBody(HttpMessageNotReadableException e) {
        return body(HttpStatus.BAD_REQUEST, "invalid_request", "Request body is not valid JSON");
    }

    @ExceptionHandler(ApiGatewayException.class)
    public ResponseEntity<Map<String, Object>> backendError(ApiGatewayException e) {
        int status = e.getStatusCode();
        if (status == HttpStatus.CONFLICT.value()) {
            return body(HttpStatus.CONFLICT, "duplicate_game", "A game with that name already exists");
        }
        if (status == HttpStatus.BAD_REQUEST.value()) {
            return body(HttpStatus.BAD_REQUEST, "invalid_request", e.getErrorMessage());
        }
        LOG.error("Video game service call failed", e);
        return body(HttpStatus.BAD_GATEWAY, "service_unavailable", "The video game service is not available");
    }

    private static ResponseEntity<Map<String, Object>> body(HttpStatus status, String type, String message) {
        return ResponseEntity.status(status).body(Map.of(
                "errorType", type,
                "message", message == null ? "" : message));
    }
}
