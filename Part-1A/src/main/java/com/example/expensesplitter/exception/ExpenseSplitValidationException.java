package com.example.expensesplitter.exception;

public class ExpenseSplitValidationException extends RuntimeException {

    private final String code;

    private final String field;

    public ExpenseSplitValidationException(String code, String detail, String field) {
        super(detail);
        this.code = code;
        this.field = field;
    }

    public String getCode() {
        return code;
    }

    public String getField() {
        return field;
    }
}
