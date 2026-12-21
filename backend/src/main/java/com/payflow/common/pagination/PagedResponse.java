package com.payflow.common.pagination;

import org.springframework.data.domain.Page;

import java.util.List;

public record PagedResponse<T>(List<T> content, int page, int size, int numberOfElements,
                               long totalElements, int totalPages, boolean first, boolean last, boolean empty) {
    public static <T> PagedResponse<T> from(Page<T> result) {
        return new PagedResponse<>(result.getContent(), result.getNumber(), result.getSize(),
                result.getNumberOfElements(), result.getTotalElements(), result.getTotalPages(),
                result.isFirst(), result.isLast(), result.isEmpty());
    }
}
