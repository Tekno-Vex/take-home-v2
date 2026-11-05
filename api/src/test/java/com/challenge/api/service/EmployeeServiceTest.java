package com.challenge.api.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.challenge.api.dto.CreateEmployeeRequest;
import com.challenge.api.exception.TerminationConflictException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;

class EmployeeServiceTest {

    private static final Instant HIRED = Instant.parse("2024-01-15T09:00:00Z");
    private static final int THREADS = 16;
    private static final int ROUNDS = 500;

    private final EmployeeService service = new EmployeeService();

    private static CreateEmployeeRequest request(Instant terminated) {
        return new CreateEmployeeRequest("Ada", "Quinn", 85_000, 34, "Analyst", "ada@example.com", HIRED, terminated);
    }

    @Test
    void summaryOfNoEmployeesIsAllZeros() {
        var summary = service.getSummary();
        assertThat(summary.total()).isZero();
        assertThat(summary.active()).isZero();
        assertThat(summary.terminated()).isZero();
    }

    @Test
    void summaryCountsActiveAndTerminated() {
        service.createEmployee(request(null));
        service.createEmployee(request(Instant.now().plusSeconds(3600)));
        service.createEmployee(request(Instant.now().minusSeconds(3600)));
        var summary = service.getSummary();
        assertThat(summary.total()).isEqualTo(3);
        assertThat(summary.active()).isEqualTo(2);
        assertThat(summary.terminated()).isEqualTo(1);
    }

    /**
     * Without synchronized, several threads can each see no date recorded and all report success. A single round rarely
     * overlaps enough to show this, so the race is repeated on a new employee each time.
     */
    @Test
    void onlyOneOfManyConcurrentTerminationsWins() throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(THREADS);
        try {
            for (int round = 0; round < ROUNDS; round++) {
                UUID uuid = service.createEmployee(request(null)).getUuid();
                CyclicBarrier barrier = new CyclicBarrier(THREADS);
                List<Callable<Instant>> tasks = new ArrayList<>();
                for (int i = 1; i <= THREADS; i++) {
                    Instant date = HIRED.plusSeconds(i);
                    tasks.add(() -> {
                        barrier.await();
                        return service.terminateEmployee(uuid, date).getContractTerminationDate();
                    });
                }
                int winners = 0;
                for (Future<Instant> result : executor.invokeAll(tasks)) {
                    try {
                        result.get();
                        winners++;
                    } catch (ExecutionException e) {
                        assertThat(e.getCause()).isInstanceOf(TerminationConflictException.class);
                    }
                }
                assertThat(winners).isEqualTo(1);
            }
        } finally {
            executor.shutdown();
        }
    }
}
