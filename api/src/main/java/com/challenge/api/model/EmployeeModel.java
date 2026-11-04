package com.challenge.api.model;

import java.time.Instant;
import java.util.UUID;
import lombok.Data;

/**
 * A class rather than a record, because the Employee interface requires setters and record fields are final.
 */
@Data
public class EmployeeModel implements Employee {

    private UUID uuid;
    private String firstName;
    private String lastName;
    private String fullName;
    private Integer salary;
    private Integer age;
    private String jobTitle;
    private String email;
    private Instant contractHireDate;

    /** The only field that changes after creation, so volatile makes the new value visible to other threads. */
    private volatile Instant contractTerminationDate;
}
