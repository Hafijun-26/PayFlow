package com.payflow.exception;

import com.payflow.common.exception.GlobalExceptionHandler;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {
    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void unexpectedErrorsReturnSafeJsonWithoutLeakingInternalMessage() {
        HttpServletRequest request = new MockHttpServletRequest("GET", "/api/employees");

        var response = handler.handleUnexpected(new IllegalStateException("database password leaked"), request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody().message()).isEqualTo("An unexpected server error occurred");
        assertThat(response.getBody().message()).doesNotContain("database password");
        assertThat(response.getBody().path()).isEqualTo("/api/employees");
    }
}
