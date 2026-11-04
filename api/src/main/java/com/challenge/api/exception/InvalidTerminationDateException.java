package com.challenge.api.exception;

import org.springframework.http.HttpStatus;

public final class InvalidTerminationDateException extends EmployeeException {

    public InvalidTerminationDateException() {
        super(HttpStatus.BAD_REQUEST, "contractTerminationDate must be after contractHireDate");
    }
}
