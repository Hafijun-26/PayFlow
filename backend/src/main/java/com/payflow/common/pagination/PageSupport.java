package com.payflow.common.pagination;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.Set;

public final class PageSupport {
    public static final int MAX_PAGE_SIZE = 100;

    private PageSupport() {
    }

    public static Pageable limitAndValidateSort(Pageable requested, Set<String> allowedSortFields) {
        requested.getSort().forEach(order -> {
            if (!allowedSortFields.contains(order.getProperty())) {
                throw new InvalidSortFieldException(order.getProperty());
            }
        });
        int size = Math.min(Math.max(requested.getPageSize(), 1), MAX_PAGE_SIZE);
        return PageRequest.of(requested.getPageNumber(), size, requested.getSort());
    }
}
