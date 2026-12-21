package com.payflow.payroll;

import com.payflow.payroll.dto.SalaryComponentRequest;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Component
public class PayrollCalculator {
    private static final BigDecimal ZERO = new BigDecimal("0.00");

    public PayrollTotals calculate(BigDecimal basicSalary, List<SalaryComponentRequest> allowances,
                                   List<SalaryComponentRequest> deductions) {
        BigDecimal basic = money(basicSalary, "Basic salary");
        BigDecimal allowanceTotal = sum(allowances, "Allowance");
        BigDecimal gross = checkedTotal(basic.add(allowanceTotal), "Gross salary");
        BigDecimal deductionTotal = sum(deductions, "Deduction");
        BigDecimal net = checkedTotal(gross.subtract(deductionTotal), "Net salary");
        if (net.signum() < 0) {
            throw new PayrollRuleViolationException("Total deductions cannot exceed gross salary");
        }
        return new PayrollTotals(basic, allowanceTotal, deductionTotal, gross, net);
    }

    public BigDecimal money(BigDecimal amount, String fieldName) {
        if (amount == null || amount.signum() < 0) {
            throw new PayrollRuleViolationException(fieldName + " cannot be negative or null");
        }
        return checkedTotal(amount.setScale(2, RoundingMode.HALF_UP), fieldName);
    }

    private BigDecimal sum(List<SalaryComponentRequest> components, String type) {
        BigDecimal total = ZERO;
        for (SalaryComponentRequest component : components) {
            BigDecimal amount = money(component.amount(), type + " amount");
            total = checkedTotal(total.add(amount), type + " total");
        }
        return total;
    }

    private BigDecimal checkedTotal(BigDecimal value, String fieldName) {
        BigDecimal scaled = value.setScale(2, RoundingMode.HALF_UP);
        if (scaled.precision() - scaled.scale() > 10) {
            throw new PayrollRuleViolationException(fieldName + " exceeds the supported maximum");
        }
        return scaled;
    }
}
