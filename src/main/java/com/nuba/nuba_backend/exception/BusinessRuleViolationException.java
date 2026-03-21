package com.nuba.nuba_backend.exception;

/**
 * Raised when a request is syntactically correct but violates a business rule.
 */
public class BusinessRuleViolationException extends RuntimeException {

    public BusinessRuleViolationException(String message) {
        super(message);
    }
}
