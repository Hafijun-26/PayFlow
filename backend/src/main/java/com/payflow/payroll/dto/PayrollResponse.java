package com.payflow.payroll.dto;

import com.payflow.payroll.PayrollStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record PayrollResponse(Long id, Long employeeId, String employeeCode, String employeeName,
                              String employeeEmail, String departmentName, int year, int month,
                              BigDecimal basicSalary, List<PayrollComponentResponse> allowances,
                              BigDecimal totalAllowances, List<PayrollComponentResponse> deductions,
                              BigDecimal totalDeductions, BigDecimal grossSalary, BigDecimal netSalary,
                              PayrollStatus status, Instant generatedAt) {
}
