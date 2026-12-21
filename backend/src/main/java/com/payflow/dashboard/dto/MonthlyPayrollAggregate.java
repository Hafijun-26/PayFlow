package com.payflow.dashboard.dto;

import java.math.BigDecimal;

public interface MonthlyPayrollAggregate {
    Integer getYear();
    Integer getMonth();
    BigDecimal getExpenditure();
}
