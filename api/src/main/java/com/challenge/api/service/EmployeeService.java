package com.challenge.api.service;

import com.challenge.api.dto.CreateEmployeeRequest;
import com.challenge.api.dto.EmployeeSummary;
import com.challenge.api.exception.EmployeeNotFoundException;
import com.challenge.api.exception.InvalidTerminationDateException;
import com.challenge.api.exception.TerminationConflictException;
import com.challenge.api.model.Employee;
import com.challenge.api.model.EmployeeModel;
import com.challenge.api.model.EmploymentStatus;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Keeps employees in memory. Logs uuids only, because names, emails and salaries are PII.
 */
@Slf4j
@Service
public class EmployeeService {

    private static final Comparator<Employee> BY_HIRE_DATE =
            Comparator.comparing(Employee::getContractHireDate).thenComparing(Employee::getUuid);

    /** Spring handles requests on many threads, and a plain HashMap is not safe for that so concurrentHashMap is used */
    private final Map<UUID, Employee> employees = new ConcurrentHashMap<>();

    public List<Employee> getAllEmployees() {
        List<Employee> result = new ArrayList<>(employees.values());
        result.sort(BY_HIRE_DATE);
        return result;
    }

    public Employee getEmployee(UUID uuid) {
        Employee employee = employees.get(uuid);
        if (employee == null) {
            throw new EmployeeNotFoundException(uuid);
        }
        return employee;
    }

    public Employee createEmployee(CreateEmployeeRequest request) {
        checkTerminationDate(request.contractHireDate(), request.contractTerminationDate());
        Employee employee = new EmployeeModel();
        employee.setUuid(UUID.randomUUID());
        employee.setFirstName(request.firstName());
        employee.setLastName(request.lastName());
        employee.setFullName(request.firstName() + " " + request.lastName());
        employee.setSalary(request.salary());
        employee.setAge(request.age());
        employee.setJobTitle(request.jobTitle());
        employee.setEmail(request.email());
        employee.setContractHireDate(request.contractHireDate());
        employee.setContractTerminationDate(request.contractTerminationDate());
        employees.put(employee.getUuid(), employee);
        log.info("Created employee {}", employee.getUuid());
        return employee;
    }

    /**
     * Synchronized (thread safe) is used so that two requests cannot both pass the check and then both set a date.
     */
    public synchronized Employee terminateEmployee(UUID uuid, Instant date) {
        Employee employee = getEmployee(uuid);
        Instant recorded = employee.getContractTerminationDate();
        if (recorded != null && !recorded.equals(date)) {
            throw new TerminationConflictException(uuid, recorded);
        }
        checkTerminationDate(employee.getContractHireDate(), date);
        employee.setContractTerminationDate(date);
        log.info("Recorded termination of employee {} on {}", uuid, date);
        return employee;
    }

    /** Each filter (status and email) is skipped when its value is null. */
    public List<Employee> searchEmployees(EmploymentStatus status, String email) {
        Instant now = Instant.now();
        List<Employee> result = new ArrayList<>();
        for (Employee employee : employees.values()) {
            boolean statusMatches = status == null || EmploymentStatus.of(employee, now) == status;
            boolean emailMatches = email == null || employee.getEmail().equalsIgnoreCase(email);
            if (statusMatches && emailMatches) {
                result.add(employee);
            }
        }
        result.sort(BY_HIRE_DATE);
        return result;
    }

    public EmployeeSummary getSummary() {
        Instant now = Instant.now();
        int active = 0;
        int terminated = 0;
        for (Employee employee : employees.values()) {
            if (EmploymentStatus.of(employee, now) == EmploymentStatus.ACTIVE) {
                active++;
            } else {
                terminated++;
            }
        }
        return new EmployeeSummary(active + terminated, active, terminated);
    }

    private void checkTerminationDate(Instant hired, Instant terminated) {
        if (terminated != null && !terminated.isAfter(hired)) {
            throw new InvalidTerminationDateException();
        }
    }
}
