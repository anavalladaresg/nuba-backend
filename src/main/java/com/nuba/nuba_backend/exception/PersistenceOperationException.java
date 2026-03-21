package com.nuba.nuba_backend.exception;

/**
 * Raised when the persistence layer cannot satisfy an expected invariant.
 */
public class PersistenceOperationException extends RuntimeException {

    public PersistenceOperationException(String message) {
        super(message);
    }

    public PersistenceOperationException(String message, Throwable cause) {
        super(message, cause);
    }
}
