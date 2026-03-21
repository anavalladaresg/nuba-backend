package com.nuba.nuba_backend.exception;

/**
 * Raised when an expected resource cannot be found.
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
