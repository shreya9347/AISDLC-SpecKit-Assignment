package com.example.expensecategorizer.integration;

public class ProviderUnavailableException extends RuntimeException {
    private final Integer httpStatus;

    public ProviderUnavailableException(String message) {
        this(message, null);
    }

    public ProviderUnavailableException(String message, Integer httpStatus) {
        super(message);
        this.httpStatus = httpStatus;
    }

    public Integer httpStatus() {
        return httpStatus;
    }
}
