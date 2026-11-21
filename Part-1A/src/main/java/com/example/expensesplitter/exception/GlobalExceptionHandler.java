package com.example.expensesplitter.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ExpenseSplitValidationException.class)
    public ResponseEntity<ProblemDetail> handleExpenseSplitValidation(
            ExpenseSplitValidationException exception) {
        return badRequest(exception.getCode(), exception.getMessage(), exception.getField());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetail> handleBeanValidation(
            MethodArgumentNotValidException exception) {
        FieldError error = exception.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .orElse(null);
        String field = error == null ? null : error.getField();
        return badRequest(validationCode(field),
                error == null ? "Request validation failed." : error.getDefaultMessage(),
                field);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ProblemDetail> handleUnreadableMessage(
            HttpMessageNotReadableException exception) {
        return badRequest("MALFORMED_JSON", "Request body is missing or malformed.", null);
    }

    private ResponseEntity<ProblemDetail> badRequest(String code, String detail, String field) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, detail);
        problem.setTitle("Invalid request");
        problem.setProperty("code", code);
        if (field != null && !field.isBlank()) {
            problem.setProperty("field", field);
        }
        return ResponseEntity.badRequest()
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(problem);
    }

    private String validationCode(String field) {
        if (field == null) {
            return "INVALID_REQUEST";
        }
        if (field.equals("amount")) {
            return "INVALID_AMOUNT";
        }
        if (field.endsWith("participantId") || field.equals("participants")) {
            return "INVALID_PARTICIPANTS";
        }
        if (field.endsWith("percentage")) {
            return "INVALID_PERCENTAGE";
        }
        return "INVALID_REQUEST";
    }
}
