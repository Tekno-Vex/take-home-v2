package com.challenge.api.controller;

import com.challenge.api.dto.CreateEmployeeRequest;
import com.challenge.api.dto.EmployeeSummary;
import com.challenge.api.dto.TerminationRequest;
import com.challenge.api.model.Employee;
import com.challenge.api.model.EmploymentStatus;
import com.challenge.api.service.EmployeeService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/employee")
public class EmployeeController {

    private final EmployeeService employeeService;

    public EmployeeController(EmployeeService employeeService) {
        this.employeeService = employeeService;
    }

    /**
     * @return All employees, unfiltered, ordered by hire date
     */
    @GetMapping
    public List<Employee> getAllEmployees() {
        return employeeService.getAllEmployees();
    }

    /**
     * @param uuid Employee UUID
     * @return Requested Employee if exists
     */
    @GetMapping("/{uuid}")
    public Employee getEmployeeByUuid(@PathVariable UUID uuid) {
        return employeeService.getEmployee(uuid);
    }

    /**
     * @param requestBody attributes of the new Employee
     * @return Newly created Employee
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Employee createEmployee(@Valid @RequestBody CreateEmployeeRequest requestBody) {
        return employeeService.createEmployee(requestBody);
    }

    /**
     * Records the end of a contract, which could otherwise only be set when the Employee is created.
     *
     * @param uuid Employee UUID
     * @param requestBody the termination date
     * @return The updated Employee
     */
    @PutMapping("/{uuid}/termination")
    public Employee terminateEmployee(@PathVariable UUID uuid, @Valid @RequestBody TerminationRequest requestBody) {
        return employeeService.terminateEmployee(uuid, requestBody.contractTerminationDate());
    }

    /**
     * @param status optional, only employees with this status
     * @param email optional, only employees with this address, ignoring case
     * @return Employees matching the filters supplied
     */
    @GetMapping("/search")
    public List<Employee> searchEmployees(
            @RequestParam(required = false) EmploymentStatus status, @RequestParam(required = false) String email) {
        return employeeService.searchEmployees(status, email);
    }

    /**
     * @return Headcount only, with no personal data
     */
    @GetMapping("/summary")
    public EmployeeSummary getSummary() {
        return employeeService.getSummary();
    }
}
