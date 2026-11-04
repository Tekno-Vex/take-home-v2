package com.challenge.api.model;

import java.time.Instant;

public enum EmploymentStatus {
    ACTIVE,
    TERMINATED;

    /** Working out the status from the dates rather than being stored, so a future termination date will eventually takes effect */
    public static EmploymentStatus of(Employee employee, Instant at) {
        Instant terminated = employee.getContractTerminationDate();
        return terminated != null && !terminated.isAfter(at) ? TERMINATED : ACTIVE;
    }
}
