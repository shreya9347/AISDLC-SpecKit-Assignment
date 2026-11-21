package com.example.expensecategorizer.integration;

public class ProviderTimeoutException extends RuntimeException {
    private final Integer httpStatus;

    public ProviderTimeoutException(String message) {
        this(message, null);
    }

    public ProviderTimeoutException(String message, Integer httpStatus) {
        super(message);
        this.httpStatus = httpStatus;
    }

    public Integer httpStatus() {
        return httpStatus;
    }
}
