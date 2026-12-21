package com.payflow.auth;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class JwtServiceTest {
    private static final String SECRET = "payflow-jwt-unit-test-secret-key-at-least-32-bytes";

    @Test
    void generatedTokenContainsSubjectAndValidatesAgainstCurrentUser() {
        Instant now = Instant.parse("2026-01-01T00:00:00Z");
        JwtService jwtService = serviceAt(now);
        UserDetails principal = principal("employee@example.test");

        String token = jwtService.generateToken(principal);

        assertThat(jwtService.extractUsername(token)).isEqualTo("employee@example.test");
        assertThat(jwtService.isTokenValid(token, principal)).isTrue();
        assertThat(jwtService.isTokenValid(token, principal("other@example.test"))).isFalse();
    }

    @Test
    void expiredAndTamperedTokensAreRejected() {
        Instant issuedAt = Instant.parse("2026-01-01T00:00:00Z");
        UserDetails principal = principal("employee@example.test");
        JwtService issuer = serviceAt(issuedAt);
        String token = issuer.generateToken(principal);
        JwtService validatorAfterExpiry = serviceAt(issuedAt.plusSeconds(2));
        String tampered = token.substring(0, token.length() - 1) + (token.endsWith("a") ? "b" : "a");

        assertThat(validatorAfterExpiry.isTokenValid(token, principal)).isFalse();
        assertThat(issuer.isTokenValid(tampered, principal)).isFalse();
    }

    private JwtService serviceAt(Instant instant) {
        JwtProperties properties = new JwtProperties();
        properties.setSecret(SECRET);
        properties.setExpirationMs(1000);
        return new JwtService(properties, Clock.fixed(instant, ZoneOffset.UTC));
    }

    private UserDetails principal(String username) {
        return User.withUsername(username).password("unused-hash").authorities("ROLE_EMPLOYEE").build();
    }
}
