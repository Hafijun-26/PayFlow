package com.payflow.employee;

import org.springframework.data.jpa.domain.Specification;

import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class EmployeeSpecifications {
    private EmployeeSpecifications() {
    }

    public static Specification<Employee> search(String query, String name, String email,
                                                 String employeeCode, Long departmentId) {
        return (root, criteriaQuery, builder) -> {
            List<Predicate> filters = new ArrayList<>();
            addTextFilter(filters, query, (pattern) -> builder.or(
                    builder.like(builder.lower(root.get("firstName")), pattern),
                    builder.like(builder.lower(root.get("lastName")), pattern),
                    builder.like(builder.lower(builder.concat(builder.concat(root.get("firstName"), " "), root.get("lastName"))), pattern),
                    builder.like(builder.lower(root.get("email")), pattern),
                    builder.like(builder.lower(root.get("employeeCode")), pattern)));
            addTextFilter(filters, name, (pattern) -> builder.or(
                    builder.like(builder.lower(root.get("firstName")), pattern),
                    builder.like(builder.lower(root.get("lastName")), pattern),
                    builder.like(builder.lower(builder.concat(builder.concat(root.get("firstName"), " "), root.get("lastName"))), pattern)));
            addTextFilter(filters, email, pattern -> builder.like(builder.lower(root.get("email")), pattern));
            addTextFilter(filters, employeeCode, pattern -> builder.like(builder.lower(root.get("employeeCode")), pattern));
            if (departmentId != null) filters.add(builder.equal(root.get("department").get("id"), departmentId));
            return builder.and(filters.toArray(Predicate[]::new));
        };
    }

    private static void addTextFilter(List<Predicate> filters, String value,
                                      java.util.function.Function<String, Predicate> predicateFactory) {
        if (value != null && !value.isBlank()) {
            String pattern = "%" + value.trim().toLowerCase(Locale.ROOT) + "%";
            filters.add(predicateFactory.apply(pattern));
        }
    }
}
