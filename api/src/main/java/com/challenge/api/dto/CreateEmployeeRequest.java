package com.challenge.api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.Instant;

/**
 * The create body. It has no uuid or fullName because the server sets those, definitely not the client.
 */
public record CreateEmployeeRequest(
        @NotBlank String firstName,
        @NotBlank String lastName,
        @NotNull @Positive Integer salary,
        @NotNull @Min(16) @Max(100) Integer age,
        @NotBlank String jobTitle,
        @NotBlank @Email String email,
        @NotNull Instant contractHireDate,
        Instant contractTerminationDate) {

    /** Removes any extra spaces. @Valid Validation runs after this, so values can still be null here which is why there is a custom strip method. */
    public CreateEmployeeRequest {
        firstName = strip(firstName);
        lastName = strip(lastName);
        jobTitle = strip(jobTitle);
        email = strip(email);
    }

    private static String strip(String value) {
        return value == null ? null : value.strip();
    }
}
