package com.payflow.auth;

import com.payflow.auth.dto.CreateHrAccountRequest;
import com.payflow.user.dto.UserResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/hr-users")
public class AdminHrAccountController {
    private final AuthService authService;

    public AdminHrAccountController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping
    public ResponseEntity<UserResponse> createHrAccount(@Valid @RequestBody CreateHrAccountRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.createHrAccount(request));
    }
}
