package com.ecommerce.domain.shared;

/** A zero-based page of results to read; {@code size} is capped to protect the database. */
public record PageRequest(int page, int size) {

    public static final int MAX_SIZE = 100;

    public PageRequest {
        if (page < 0) {
            throw new DomainValidationException("page must be zero or greater");
        }
        if (size < 1 || size > MAX_SIZE) {
            throw new DomainValidationException("size must be between 1 and " + MAX_SIZE);
        }
    }

    /** Number of rows to skip before this page. */
    public long offset() {
        return (long) page * size;
    }
}
