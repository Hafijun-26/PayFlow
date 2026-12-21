package com.payflow.dashboard.dto;

import java.math.BigDecimal;

public record MonthlyPayrollSummary(int year, int month, BigDecimal expenditure) { }
