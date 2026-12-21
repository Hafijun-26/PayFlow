package com.payflow.common.pagination;

public class InvalidSortFieldException extends RuntimeException {
    public InvalidSortFieldException(String field) {
        super("Sorting by '" + field + "' is not supported");
    }
}
