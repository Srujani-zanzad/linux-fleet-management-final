package com.fleetmanager.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * GlobalExceptionHandler is a centralized exception handling component for the REST API.
 * 
 * It uses Spring's @RestControllerAdvice annotation to intercept and handle exceptions
 * thrown by any controller in the application. This ensures consistent error responses
 * across all endpoints and eliminates the need for redundant try-catch blocks in controllers.
 * 
 * Handled exceptions:
 * - IllegalArgumentException: Returns 400 Bad Request
 * - RuntimeException with "not found" in message: Returns 404 Not Found
 * - Generic Exception: Returns 500 Internal Server Error
 * 
 * @author Fleet Management Team
 * @version 1.0.0
 */
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {
    
    private static final DateTimeFormatter ISO_FORMATTER = 
        DateTimeFormatter.ISO_INSTANT.withZone(ZoneId.of("UTC"));
    
    /**
     * Handles IllegalArgumentException exceptions.
     * 
     * Typically thrown when invalid arguments are passed to a method.
     * Returns HTTP 400 Bad Request status.
     * 
     * @param ex the IllegalArgumentException that was thrown
     * @param request the web request
     * @return ResponseEntity containing ErrorResponse with status 400
     */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleIllegalArgumentException(
            IllegalArgumentException ex,
            WebRequest request) {
        
        log.error("Illegal argument exception: {}", ex.getMessage(), ex);
        
        ErrorResponse errorResponse = new ErrorResponse(
            ex.getMessage() != null ? ex.getMessage() : "Invalid argument provided",
            HttpStatus.BAD_REQUEST.value(),
            getCurrentTimestamp(),
            getRequestPath(request)
        );
        
        return ResponseEntity
            .status(HttpStatus.BAD_REQUEST)
            .body(errorResponse);
    }
    
    /**
     * Handles NodeNotFoundException.
     * Returns HTTP 404 Not Found.
     */
    @ExceptionHandler(NodeNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNodeNotFound(
            NodeNotFoundException ex,
            WebRequest request) {
        
        log.error("Resource not found: {}", ex.getMessage(), ex);
        
        ErrorResponse errorResponse = new ErrorResponse(
            ex.getMessage(),
            HttpStatus.NOT_FOUND.value(),
            getCurrentTimestamp(),
            getRequestPath(request)
        );
        
        return ResponseEntity
            .status(HttpStatus.NOT_FOUND)
            .body(errorResponse);
    }

    /**
     * Handles InvalidStatusException.
     * Returns HTTP 400 Bad Request.
     */
    @ExceptionHandler(InvalidStatusException.class)
    public ResponseEntity<ErrorResponse> handleInvalidStatus(
            InvalidStatusException ex,
            WebRequest request) {
        
        log.error("Invalid status: {}", ex.getMessage(), ex);
        
        ErrorResponse errorResponse = new ErrorResponse(
            ex.getMessage(),
            HttpStatus.BAD_REQUEST.value(),
            getCurrentTimestamp(),
            getRequestPath(request)
        );
        
        return ResponseEntity
            .status(HttpStatus.BAD_REQUEST)
            .body(errorResponse);
    }

    /**
     * Handles MetricsCollectionException.
     * Returns HTTP 422 Unprocessable Entity.
     */
    @ExceptionHandler(MetricsCollectionException.class)
    public ResponseEntity<ErrorResponse> handleMetricsCollection(
            MetricsCollectionException ex,
            WebRequest request) {
        
        log.error("Metrics collection failed: {}", ex.getMessage(), ex);
        
        ErrorResponse errorResponse = new ErrorResponse(
            ex.getMessage(),
            HttpStatus.UNPROCESSABLE_ENTITY.value(),
            getCurrentTimestamp(),
            getRequestPath(request)
        );
        
        return ResponseEntity
            .status(HttpStatus.UNPROCESSABLE_ENTITY)
            .body(errorResponse);
    }
    
    /**
     * Handles generic Exception exceptions (catch-all handler).
     * 
     * This handler catches any exception not caught by more specific handlers.
     * Returns HTTP 500 Internal Server Error status.
     * 
     * @param ex the Exception that was thrown
     * @param request the web request
     * @return ResponseEntity containing ErrorResponse with status 500
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGlobalException(
            Exception ex,
            WebRequest request) {
        // Log full exception server-side for diagnostics (stacktrace included)
        log.error("Global exception handler caught unexpected error", ex);

        // For the generic catch-all handler we must not leak internal exception messages
        // to API clients. Return a fixed, non-leaking message while keeping the
        // server-side logs detailed.
        String clientMessage = "An unexpected error occurred. Please contact support.";

        ErrorResponse errorResponse = new ErrorResponse(
            clientMessage,
            HttpStatus.INTERNAL_SERVER_ERROR.value(),
            getCurrentTimestamp(),
            getRequestPath(request)
        );
        
        return ResponseEntity
            .status(HttpStatus.INTERNAL_SERVER_ERROR)
            .body(errorResponse);
    }
    
    /**
     * Gets the current timestamp in ISO-8601 format (UTC).
     * 
     * @return ISO-8601 formatted timestamp string
     */
    private String getCurrentTimestamp() {
        return ISO_FORMATTER.format(Instant.now());
    }
    
    /**
     * Extracts the request path from the WebRequest.
     * 
     * @param request the web request
     * @return the request path, or null if not available
     */
    private String getRequestPath(WebRequest request) {
        return request.getDescription(false).replace("uri=", "");
    }
}
