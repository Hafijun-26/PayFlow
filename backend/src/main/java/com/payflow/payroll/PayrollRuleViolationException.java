package com.payflow.payroll;

public class PayrollRuleViolationException extends RuntimeException {
    public PayrollRuleViolationException(String message) {
        super(message);
    }
}
