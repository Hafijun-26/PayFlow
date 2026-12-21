package com.payflow.dashboard.dto;

import com.payflow.payroll.PayrollStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record RecentPayrollActivity(Long payrollId, String employeeCode, String employeeName, String departmentName,
                                    int year, int month, BigDecimal netSalary, PayrollStatus status, Instant generatedAt) { }
