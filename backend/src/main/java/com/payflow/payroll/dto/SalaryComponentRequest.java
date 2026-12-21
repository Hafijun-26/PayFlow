package com.payflow.payroll.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record SalaryComponentRequest(
        @NotBlank @Size(max = 80) String name,
        @NotNull @DecimalMin(value = "0.00") @Digits(integer = 10, fraction = 4) BigDecimal amount
) {
}
