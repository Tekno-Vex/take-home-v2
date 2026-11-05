package com.challenge.api.config;

import com.challenge.api.dto.CreateEmployeeRequest;
import com.challenge.api.service.EmployeeService;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Adds mock employees at startup, in place of a real data source.
 */
@Configuration
public class MockDataLoader {

    @Bean
    CommandLineRunner loadMockEmployees(EmployeeService service) {
        return args -> {
            Instant now = Instant.now();
            service.createEmployee(new CreateEmployeeRequest(
                    "Priya",
                    "Raman",
                    142_000,
                    41,
                    "Engineering Manager",
                    "priya.raman@example.com",
                    now.minus(1900, ChronoUnit.DAYS),
                    null));
            service.createEmployee(new CreateEmployeeRequest(
                    "Marcus",
                    "Bell",
                    98_000,
                    29,
                    "Software Engineer",
                    "marcus.bell@example.com",
                    now.minus(640, ChronoUnit.DAYS),
                    null));
            service.createEmployee(new CreateEmployeeRequest(
                    "Elena",
                    "Novak",
                    87_500,
                    35,
                    "Security Analyst",
                    "elena.novak@example.com",
                    now.minus(1200, ChronoUnit.DAYS),
                    now.plus(14, ChronoUnit.DAYS)));
            service.createEmployee(new CreateEmployeeRequest(
                    "Tomas",
                    "Rivera",
                    76_000,
                    52,
                    "Support Lead",
                    "tomas.rivera@example.com",
                    now.minus(2400, ChronoUnit.DAYS),
                    now.minus(30, ChronoUnit.DAYS)));
        };
    }
}
