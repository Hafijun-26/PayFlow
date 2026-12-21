package com.payflow.payroll;

import org.springframework.data.jpa.domain.Specification;

public final class PayrollSpecifications {
    private PayrollSpecifications() {
    }

    public static Specification<Payroll> filter(Long employeeId, Integer year, Integer month) {
        return (root, query, builder) -> {
            var predicates = new java.util.ArrayList<jakarta.persistence.criteria.Predicate>();
            if (employeeId != null) predicates.add(builder.equal(root.get("employee").get("id"), employeeId));
            if (year != null) predicates.add(builder.equal(root.get("year"), year));
            if (month != null) predicates.add(builder.equal(root.get("month"), month));
            return builder.and(predicates.toArray(jakarta.persistence.criteria.Predicate[]::new));
        };
    }
}
