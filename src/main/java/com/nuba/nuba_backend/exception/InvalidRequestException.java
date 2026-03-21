package com.nuba.nuba_backend.exception;

/**
 * Raised when a request payload is semantically invalid after basic bean validation.
 */
public class InvalidRequestException extends RuntimeException {

    public InvalidRequestException(String message) {
        super(message);
    }
}
