package com.payflow.employee.dto;

import com.payflow.employee.EmploymentStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record EmployeeResponse(Long id, String employeeCode, String firstName, String lastName,
                               String email, String phone, LocalDate hireDate, EmploymentStatus status,
                               BigDecimal baseSalary, Long departmentId, Long userId,
                               Instant createdAt, Instant updatedAt) {
}
