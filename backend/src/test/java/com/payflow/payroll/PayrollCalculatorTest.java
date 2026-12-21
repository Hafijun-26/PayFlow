package com.payflow.payroll;

import com.payflow.payroll.dto.SalaryComponentRequest;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PayrollCalculatorTest {
    private final PayrollCalculator calculator = new PayrollCalculator();

    @Test
    void calculatesGrossAndNetWithHalfUpRoundingToCents() {
        PayrollTotals totals = calculator.calculate(new BigDecimal("1000.00"),
                List.of(new SalaryComponentRequest("Housing", new BigDecimal("100.005")),
                        new SalaryComponentRequest("Transport", new BigDecimal("5.00"))),
                List.of(new SalaryComponentRequest("Tax", new BigDecimal("10.005")),
                        new SalaryComponentRequest("Insurance", new BigDecimal("2.00"))));

        assertThat(totals.basicSalary()).isEqualByComparingTo("1000.00");
        assertThat(totals.totalAllowances()).isEqualByComparingTo("105.01");
        assertThat(totals.grossSalary()).isEqualByComparingTo("1105.01");
        assertThat(totals.totalDeductions()).isEqualByComparingTo("12.01");
        assertThat(totals.netSalary()).isEqualByComparingTo("1093.00");
    }

    @Test
    void rejectsNegativeBasicAndComponentAmounts() {
        assertThatThrownBy(() -> calculator.calculate(new BigDecimal("-1.00"), List.of(), List.of()))
                .isInstanceOf(PayrollRuleViolationException.class);
        assertThatThrownBy(() -> calculator.calculate(new BigDecimal("100.00"),
                List.of(new SalaryComponentRequest("Allowance", new BigDecimal("-0.01"))), List.of()))
                .isInstanceOf(PayrollRuleViolationException.class);
    }

    @Test
    void preventsNetSalaryFromBecomingNegative() {
        assertThatThrownBy(() -> calculator.calculate(new BigDecimal("100.00"), List.of(),
                List.of(new SalaryComponentRequest("Deduction", new BigDecimal("100.01")))))
                .isInstanceOf(PayrollRuleViolationException.class)
                .hasMessage("Total deductions cannot exceed gross salary");
    }
}
