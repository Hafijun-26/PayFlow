package com.payflow.payroll;

import java.math.BigDecimal;

public record PayrollTotals(BigDecimal basicSalary, BigDecimal totalAllowances,
                            BigDecimal totalDeductions, BigDecimal grossSalary, BigDecimal netSalary) {
}
