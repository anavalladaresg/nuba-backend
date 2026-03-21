package com.nuba.nuba_backend.exception;

/**
 * Raised when the current request is expected to be authenticated but
 * no usable JWT principal is available.
 */
public class UnauthenticatedException extends RuntimeException {

    public UnauthenticatedException(String message) {
        super(message);
    }
}
