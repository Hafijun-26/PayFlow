package com.payflow.department;

import com.payflow.common.exception.ResourceConflictException;
import com.payflow.common.exception.ResourceNotFoundException;
import com.payflow.common.pagination.PageSupport;
import com.payflow.department.dto.DepartmentRequest;
import com.payflow.department.dto.DepartmentResponse;
import com.payflow.employee.EmployeeRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Set;

@Service
public class DepartmentService {
    private static final Set<String> SORT_FIELDS = Set.of("id", "code", "name", "active", "createdAt", "updatedAt");

    private final DepartmentRepository departmentRepository;
    private final EmployeeRepository employeeRepository;

    public DepartmentService(DepartmentRepository departmentRepository, EmployeeRepository employeeRepository) {
        this.departmentRepository = departmentRepository;
        this.employeeRepository = employeeRepository;
    }

    @Transactional
    public DepartmentResponse create(DepartmentRequest request) {
        ensureUnique(request, null);
        Department department = new Department(request.code().trim(), request.name().trim(), trimToNull(request.description()));
        if (request.active() != null) department.setActive(request.active());
        return toResponse(departmentRepository.save(department));
    }

    @Transactional(readOnly = true)
    public Page<DepartmentResponse> list(Pageable pageable) {
        Pageable safePageable = PageSupport.limitAndValidateSort(pageable, SORT_FIELDS);
        return departmentRepository.findAll(safePageable).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public DepartmentResponse getById(Long id) {
        return toResponse(getDepartment(id));
    }

    @Transactional
    public DepartmentResponse update(Long id, DepartmentRequest request) {
        Department department = getDepartment(id);
        ensureUnique(request, id);
        department.setCode(request.code().trim());
        department.setName(request.name().trim());
        department.setDescription(trimToNull(request.description()));
        if (request.active() != null) department.setActive(request.active());
        return toResponse(departmentRepository.save(department));
    }

    @Transactional
    public void delete(Long id) {
        Department department = getDepartment(id);
        if (employeeRepository.existsByDepartmentId(id)) {
            throw new ResourceConflictException("Department cannot be deleted while employees are assigned to it");
        }
        departmentRepository.delete(department);
    }

    private Department getDepartment(Long id) {
        return departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Department " + id + " was not found"));
    }

    private void ensureUnique(DepartmentRequest request, Long exceptId) {
        String code = request.code().trim();
        String normalizedName = request.name().trim().toLowerCase(Locale.ROOT);
        boolean codeExists = exceptId == null
                ? departmentRepository.existsByCodeIgnoreCase(code)
                : departmentRepository.existsByCodeIgnoreCaseAndIdNot(code, exceptId);
        if (codeExists) throw new ResourceConflictException("Department code already exists");

        boolean nameExists = exceptId == null
                ? departmentRepository.existsByNameIgnoreCase(normalizedName)
                : departmentRepository.existsByNormalizedNameAndIdNot(normalizedName, exceptId);
        if (nameExists) throw new ResourceConflictException("Department name already exists");
    }

    private DepartmentResponse toResponse(Department department) {
        return new DepartmentResponse(department.getId(), department.getCode(), department.getName(),
                department.getDescription(), department.isActive(), department.getCreatedAt(), department.getUpdatedAt());
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) return null;
        return value.trim();
    }
}
