package com.fleetmanager.exception;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Getter;

import static com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL;

/**
 * ErrorResponse represents a standardized error response structure for REST API exceptions.
 * 
 * This class is used to return consistent error information to API clients,
 * including the error message, HTTP status code, timestamp, and the request path.
 * Fields that are null are omitted from the JSON response.
 * 
 * @author Fleet Management Team
 * @version 1.0.0
 */
@JsonInclude(NON_NULL)
@AllArgsConstructor
@Getter
public class ErrorResponse {
    
    private String message;
    private int statusCode;
    private String timestamp;
    private String path;
}
