package com.payflow.department.dto;

import java.time.Instant;

public record DepartmentResponse(Long id, String code, String name, String description,
                                boolean active, Instant createdAt, Instant updatedAt) {
}
