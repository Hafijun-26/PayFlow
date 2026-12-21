package com.payflow.payroll.dto;

import com.payflow.payroll.PayrollComponentType;

import java.math.BigDecimal;

public record PayrollComponentResponse(String name, PayrollComponentType type, BigDecimal amount) {
}
