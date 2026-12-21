package com.payflow.dashboard.dto;

import com.payflow.employee.Employee;
import com.payflow.employee.EmploymentStatus;

import java.time.LocalDate;

public record EmployeeProfileSummary(Long id, String employeeCode, String firstName, String lastName, String email,
                                     String departmentName, EmploymentStatus status, LocalDate hireDate) {
    public static EmployeeProfileSummary from(Employee employee) {
        return new EmployeeProfileSummary(employee.getId(), employee.getEmployeeCode(), employee.getFirstName(),
                employee.getLastName(), employee.getEmail(), employee.getDepartment().getName(),
                employee.getStatus(), employee.getHireDate());
    }
}
