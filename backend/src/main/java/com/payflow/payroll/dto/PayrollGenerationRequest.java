package com.payflow.payroll.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

public record PayrollGenerationRequest(
        @NotNull @Positive Long employeeId,
        @Min(2000) @Max(2100) int year,
        @Min(1) @Max(12) int month,
        @Size(max = 20) List<@NotNull @Valid SalaryComponentRequest> allowances,
        @Size(max = 20) List<@NotNull @Valid SalaryComponentRequest> deductions
) {
    public PayrollGenerationRequest {
        allowances = allowances == null ? List.of() : java.util.Collections.unmodifiableList(new java.util.ArrayList<>(allowances));
        deductions = deductions == null ? List.of() : java.util.Collections.unmodifiableList(new java.util.ArrayList<>(deductions));
    }
}
