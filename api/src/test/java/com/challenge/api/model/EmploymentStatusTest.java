package com.challenge.api.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class EmploymentStatusTest {

    private static final Instant NOW = Instant.parse("2025-06-01T00:00:00Z");

    private static EmploymentStatus statusWithTerminationDate(Instant terminated) {
        Employee employee = new EmployeeModel();
        employee.setContractTerminationDate(terminated);
        return EmploymentStatus.of(employee, NOW);
    }

    @Test
    void noTerminationDateIsActive() {
        assertThat(statusWithTerminationDate(null)).isEqualTo(EmploymentStatus.ACTIVE);
    }

    @Test
    void futureTerminationDateIsStillActive() {
        assertThat(statusWithTerminationDate(NOW.plusSeconds(1))).isEqualTo(EmploymentStatus.ACTIVE);
    }

    @Test
    void terminationDateOfExactlyNowIsTerminated() {
        assertThat(statusWithTerminationDate(NOW)).isEqualTo(EmploymentStatus.TERMINATED);
    }

    @Test
    void pastTerminationDateIsTerminated() {
        assertThat(statusWithTerminationDate(NOW.minusSeconds(1))).isEqualTo(EmploymentStatus.TERMINATED);
    }
}
