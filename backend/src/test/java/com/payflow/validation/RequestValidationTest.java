package com.payflow.validation;

import com.payflow.employee.EmploymentStatus;
import com.payflow.employee.dto.EmployeeRequest;
import com.payflow.user.dto.UserRequest;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

class RequestValidationTest {
    private static Validator validator;
    private static jakarta.validation.ValidatorFactory validatorFactory;

    @BeforeAll
    static void createValidator() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void closeValidator() {
        validatorFactory.close();
    }

    @Test
    void rejectsNegativeSalaryAndInvalidEmployeeEmail() {
        EmployeeRequest request = new EmployeeRequest("E-1", "Test", "Employee", "not-an-email", null,
                LocalDate.now(), EmploymentStatus.ACTIVE, new BigDecimal("-1.00"), 1L, null);

        Set<String> invalidFields = validator.validate(request).stream()
                .map(error -> error.getPropertyPath().toString())
                .collect(Collectors.toSet());

        assertThat(invalidFields).contains("email", "baseSalary");
    }

    @Test
    void rejectsMalformedEmailAndShortInitialPassword() {
        UserRequest request = new UserRequest("bad-email", "short", "New User", Set.of());

        Set<String> invalidFields = validator.validate(request).stream()
                .map(error -> error.getPropertyPath().toString())
                .collect(Collectors.toSet());

        assertThat(invalidFields).contains("email", "initialPassword");
    }
}
