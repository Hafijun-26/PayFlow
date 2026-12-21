package com.payflow.dashboard.dto;

import com.payflow.payroll.Payroll;
import com.payflow.payroll.PayrollStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record PayrollSummary(Long id, int year, int month, BigDecimal basicSalary, BigDecimal totalAllowances,
                             BigDecimal totalDeductions, BigDecimal grossSalary, BigDecimal netSalary,
                             PayrollStatus status, Instant generatedAt) {
    public static PayrollSummary from(Payroll payroll) {
        return new PayrollSummary(payroll.getId(), payroll.getYear(), payroll.getMonth(), payroll.getBasicSalary(),
                payroll.getTotalAllowances(), payroll.getTotalDeductions(), payroll.getGrossSalary(),
                payroll.getNetSalary(), payroll.getStatus(), payroll.getGeneratedAt());
    }
}
