package com.payflow.auth;

public class PasswordPolicyException extends RuntimeException {
    public PasswordPolicyException() {
        super("Password must not exceed 72 UTF-8 bytes");
    }
}
