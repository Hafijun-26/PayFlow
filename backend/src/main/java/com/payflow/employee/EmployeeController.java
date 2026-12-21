package com.payflow.employee;

import com.payflow.employee.dto.EmployeeRequest;
import com.payflow.employee.dto.EmployeeResponse;
import com.payflow.common.pagination.PagedResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/employees")
public class EmployeeController {
    private final EmployeeService employeeService;

    public EmployeeController(EmployeeService employeeService) {
        this.employeeService = employeeService;
    }

    @PostMapping
    public ResponseEntity<EmployeeResponse> create(@Valid @RequestBody EmployeeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(employeeService.create(request));
    }

    @GetMapping
    public PagedResponse<EmployeeResponse> search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String email,
            @RequestParam(required = false) String employeeCode,
            @RequestParam(required = false) @Positive Long departmentId,
            @PageableDefault(size = 20, sort = "lastName") Pageable pageable) {
        return PagedResponse.from(employeeService.search(q, name, email, employeeCode, departmentId, pageable));
    }

    @GetMapping("/me")
    public EmployeeResponse getOwnProfile(@AuthenticationPrincipal UserDetails principal) {
        return employeeService.getOwnProfile(principal.getUsername());
    }

    @GetMapping("/{id}")
    public EmployeeResponse getById(@PathVariable @Positive Long id) {
        return employeeService.getById(id);
    }

    @PutMapping("/{id}")
    public EmployeeResponse update(@PathVariable @Positive Long id, @Valid @RequestBody EmployeeRequest request) {
        return employeeService.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable @Positive Long id) {
        employeeService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
