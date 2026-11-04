package com.challenge.api.exception;

import java.time.Instant;
import java.util.UUID;
import org.springframework.http.HttpStatus;

public final class TerminationConflictException extends EmployeeException {

    public TerminationConflictException(UUID uuid, Instant recorded) {
        super(HttpStatus.CONFLICT, "Employee %s already has termination date %s".formatted(uuid, recorded));
    }
}
