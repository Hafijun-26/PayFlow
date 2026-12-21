package com.payflow.employee;

import com.payflow.common.exception.ResourceConflictException;
import com.payflow.common.exception.ResourceNotFoundException;
import com.payflow.common.pagination.PageSupport;
import com.payflow.department.Department;
import com.payflow.department.DepartmentRepository;
import com.payflow.employee.dto.EmployeeRequest;
import com.payflow.employee.dto.EmployeeResponse;
import com.payflow.user.User;
import com.payflow.user.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Set;

@Service
public class EmployeeService {
    private static final Set<String> SORT_FIELDS = Set.of("id", "employeeCode", "firstName", "lastName", "email",
            "hireDate", "status", "baseSalary", "createdAt", "updatedAt");

    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;
    private final UserRepository userRepository;

    public EmployeeService(EmployeeRepository employeeRepository, DepartmentRepository departmentRepository,
                          UserRepository userRepository) {
        this.employeeRepository = employeeRepository;
        this.departmentRepository = departmentRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public EmployeeResponse create(EmployeeRequest request) {
        ensureUnique(request, null);
        Department department = getDepartment(request.departmentId());
        Employee employee = new Employee(request.employeeCode().trim(), request.firstName().trim(), request.lastName().trim(),
                normalizeEmail(request.email()), request.hireDate(), request.baseSalary(), department);
        employee.setPhone(trimToNull(request.phone()));
        employee.setStatus(request.status());
        if (request.userId() != null) employee.setUser(getAvailableUser(request.userId(), null));
        return toResponse(employeeRepository.save(employee));
    }

    @Transactional(readOnly = true)
    public Page<EmployeeResponse> search(String query, String name, String email, String employeeCode,
                                         Long departmentId, Pageable pageable) {
        Pageable safePageable = PageSupport.limitAndValidateSort(pageable, SORT_FIELDS);
        Specification<Employee> specification = EmployeeSpecifications.search(query, name, email, employeeCode, departmentId);
        return employeeRepository.findAll(specification, safePageable).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public EmployeeResponse getById(Long id) {
        return toResponse(getEmployee(id));
    }

    @Transactional(readOnly = true)
    public EmployeeResponse getOwnProfile(String email) {
        Employee employee = employeeRepository.findByUserEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("No employee profile is linked to the current account"));
        return toResponse(employee);
    }

    @Transactional
    public EmployeeResponse update(Long id, EmployeeRequest request) {
        Employee employee = getEmployee(id);
        ensureUnique(request, id);
        employee.setEmployeeCode(request.employeeCode().trim());
        employee.setFirstName(request.firstName().trim());
        employee.setLastName(request.lastName().trim());
        employee.setEmail(normalizeEmail(request.email()));
        employee.setPhone(trimToNull(request.phone()));
        employee.setHireDate(request.hireDate());
        employee.setStatus(request.status());
        employee.setBaseSalary(request.baseSalary());
        employee.setDepartment(getDepartment(request.departmentId()));
        if (request.userId() != null) employee.setUser(getAvailableUser(request.userId(), id));
        return toResponse(employeeRepository.save(employee));
    }

    @Transactional
    public void delete(Long id) {
        employeeRepository.delete(getEmployee(id));
    }

    private Employee getEmployee(Long id) {
        return employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Employee " + id + " was not found"));
    }

    private Department getDepartment(Long id) {
        return departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Department " + id + " was not found"));
    }

    private User getAvailableUser(Long userId, Long employeeId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User " + userId + " was not found"));
        boolean assigned = employeeId == null
                ? employeeRepository.existsByUserId(userId)
                : employeeRepository.existsByUserIdAndIdNot(userId, employeeId);
        if (assigned) throw new ResourceConflictException("User account is already linked to an employee profile");
        return user;
    }

    private void ensureUnique(EmployeeRequest request, Long exceptId) {
        String code = request.employeeCode().trim();
        String email = normalizeEmail(request.email());
        boolean codeExists = exceptId == null
                ? employeeRepository.existsByEmployeeCodeIgnoreCase(code)
                : employeeRepository.existsByEmployeeCodeIgnoreCaseAndIdNot(code, exceptId);
        if (codeExists) throw new ResourceConflictException("Employee code already exists");

        boolean emailExists = exceptId == null
                ? employeeRepository.existsByEmailIgnoreCase(email)
                : employeeRepository.existsByEmailIgnoreCaseAndIdNot(email, exceptId);
        if (emailExists) throw new ResourceConflictException("Employee email already exists");
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) return null;
        return value.trim();
    }

    private EmployeeResponse toResponse(Employee employee) {
        return new EmployeeResponse(employee.getId(), employee.getEmployeeCode(), employee.getFirstName(),
                employee.getLastName(), employee.getEmail(), employee.getPhone(), employee.getHireDate(),
                employee.getStatus(), employee.getBaseSalary(), employee.getDepartment().getId(),
                employee.getUser() == null ? null : employee.getUser().getId(), employee.getCreatedAt(), employee.getUpdatedAt());
    }
}
