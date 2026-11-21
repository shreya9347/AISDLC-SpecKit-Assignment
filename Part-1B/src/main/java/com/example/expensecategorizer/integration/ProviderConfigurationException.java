package com.example.expensecategorizer.integration;

public class ProviderConfigurationException extends RuntimeException {
    private final Integer httpStatus;

    public ProviderConfigurationException(String message) {
        this(message, null);
    }

    public ProviderConfigurationException(String message, Integer httpStatus) {
        super(message);
        this.httpStatus = httpStatus;
    }

    public Integer httpStatus() {
        return httpStatus;
    }
}
