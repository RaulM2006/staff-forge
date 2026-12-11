package com.staffforge.allocation.exception;

public class DuplicateAllocationException extends RuntimeException {
    public DuplicateAllocationException(String message) {
        super(message);
    }
}