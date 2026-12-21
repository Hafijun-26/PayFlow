package com.payflow.dashboard.dto;

import java.math.BigDecimal;

public interface PayrollPeriodAggregate {
    Long getRecordCount();
    BigDecimal getExpenditure();
    Long getGeneratedCount();
    Long getPaidCount();
}
