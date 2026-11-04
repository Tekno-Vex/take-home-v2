package com.challenge.api.exception;

import java.util.UUID;
import org.springframework.http.HttpStatus;

public final class EmployeeNotFoundException extends EmployeeException {

    public EmployeeNotFoundException(UUID uuid) {
        super(HttpStatus.NOT_FOUND, "No employee exists with uuid " + uuid);
    }
}
