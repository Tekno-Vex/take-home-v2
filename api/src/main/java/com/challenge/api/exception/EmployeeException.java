package com.challenge.api.exception;

import org.springframework.http.HttpStatus;

/**
 * Sealed so the permits list is the only set of ways the service can refuse a request.
 */
public abstract sealed class EmployeeException extends RuntimeException
        permits EmployeeNotFoundException, InvalidTerminationDateException, TerminationConflictException {

    private final HttpStatus status;

    protected EmployeeException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
