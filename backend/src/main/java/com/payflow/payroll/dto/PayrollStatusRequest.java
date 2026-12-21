package com.payflow.payroll.dto;

import com.payflow.payroll.PayrollStatus;
import jakarta.validation.constraints.NotNull;

public record PayrollStatusRequest(@NotNull PayrollStatus status) {
}
