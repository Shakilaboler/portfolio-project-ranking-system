package com.kenzie.capstone.service.client;

import com.amazonaws.AmazonServiceException;

/**
 * Raised when the Lambda API cannot be reached or answers with an error.
 * {@link #getStatusCode()} holds the HTTP status when there was one.
 */
public class ApiGatewayException extends AmazonServiceException {

    public ApiGatewayException(String errorMessage) {
        super(errorMessage);
    }

    public ApiGatewayException(String errorMessage, Exception cause) {
        super(errorMessage, cause);
    }

    public ApiGatewayException(String errorMessage, int statusCode) {
        super(errorMessage);
        setStatusCode(statusCode);
    }
}
