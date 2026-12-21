package com.payflow.payroll;

import com.payflow.common.pagination.PagedResponse;
import com.payflow.payroll.dto.PayrollGenerationRequest;
import com.payflow.payroll.dto.PayrollResponse;
import com.payflow.payroll.dto.PayrollStatusRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/payroll")
public class PayrollController {
    private final PayrollService payrollService;

    public PayrollController(PayrollService payrollService) {
        this.payrollService = payrollService;
    }

    @PostMapping("/generate")
    public ResponseEntity<PayrollResponse> generate(@Valid @RequestBody PayrollGenerationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(payrollService.generate(request));
    }

    @GetMapping
    public PagedResponse<PayrollResponse> history(
            @RequestParam(required = false) @Positive Long employeeId,
            @RequestParam(required = false) @Min(2000) @Max(2100) Integer year,
            @RequestParam(required = false) @Min(1) @Max(12) Integer month,
            @PageableDefault(size = 20, sort = "generatedAt", direction = org.springframework.data.domain.Sort.Direction.DESC)
            Pageable pageable) {
        return PagedResponse.from(payrollService.history(employeeId, year, month, pageable));
    }

    @GetMapping("/my")
    public PagedResponse<PayrollResponse> ownHistory(@AuthenticationPrincipal UserDetails principal,
            @PageableDefault(size = 20, sort = "generatedAt", direction = org.springframework.data.domain.Sort.Direction.DESC)
            Pageable pageable) {
        return PagedResponse.from(payrollService.ownHistory(principal.getUsername(), pageable));
    }

    @GetMapping("/my/{id}")
    public PayrollResponse getOwnById(@PathVariable @Positive Long id,
                                      @AuthenticationPrincipal UserDetails principal) {
        return payrollService.getOwnById(id, principal.getUsername());
    }

    @GetMapping("/{id}")
    public PayrollResponse getById(@PathVariable @Positive Long id) {
        return payrollService.getById(id);
    }

    @PatchMapping("/{id}/status")
    public PayrollResponse updateStatus(@PathVariable @Positive Long id,
                                        @Valid @RequestBody PayrollStatusRequest request) {
        return payrollService.updateStatus(id, request);
    }
}
