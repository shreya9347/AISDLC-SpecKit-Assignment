package com.example.expensecategorizer.api;

import com.example.expensecategorizer.integration.ProviderConfigurationException;
import com.example.expensecategorizer.integration.ProviderTimeoutException;
import com.example.expensecategorizer.integration.ProviderUnavailableException;
import com.example.expensecategorizer.service.InvalidModelOutputException;
import com.example.expensecategorizer.service.OutputInvariantException;
import jakarta.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetails> handleValidation(
            MethodArgumentNotValidException exception,
            HttpServletRequest request) {
        List<ProblemDetails.FieldErrorDetail> fields = new ArrayList<>();
        exception.getBindingResult().getFieldErrors().forEach(error ->
                fields.add(new ProblemDetails.FieldErrorDetail(error.getField(), error.getDefaultMessage())));
        return problem(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR",
                "Invalid expense categorization request", "One or more required fields are invalid.",
                request, fields);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ProblemDetails> handleMalformedJson(
            HttpMessageNotReadableException exception,
            HttpServletRequest request) {
        return problem(HttpStatus.BAD_REQUEST, "MALFORMED_REQUEST",
                "Malformed request", "The request body is not valid JSON.",
                request, List.of());
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ProblemDetails> handleMediaType(
            HttpMediaTypeNotSupportedException exception,
            HttpServletRequest request) {
        return problem(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "UNSUPPORTED_MEDIA_TYPE",
                "Unsupported media type", "Use application/json.",
                request, List.of());
    }

    @ExceptionHandler(InvalidModelOutputException.class)
    public ResponseEntity<ProblemDetails> handleInvalidModel(
            InvalidModelOutputException exception,
            HttpServletRequest request) {
        return problem(HttpStatus.BAD_GATEWAY, "MODEL_OUTPUT_INVALID",
                "Provider response invalid", "The provider response did not satisfy the output contract.",
                request, List.of());
    }

    @ExceptionHandler(OutputInvariantException.class)
    public ResponseEntity<ProblemDetails> handleInvariant(
            OutputInvariantException exception,
            HttpServletRequest request) {
        return problem(HttpStatus.BAD_GATEWAY, "MODEL_INVARIANT_VIOLATION",
                "Provider response violates invariants",
                "The provider response violated an independent output invariant.",
                request, List.of());
    }

    @ExceptionHandler(ProviderUnavailableException.class)
    public ResponseEntity<ProblemDetails> handleUnavailable(
            ProviderUnavailableException exception,
            HttpServletRequest request) {
        return problem(HttpStatus.SERVICE_UNAVAILABLE, "MODEL_PROVIDER_UNAVAILABLE",
                "Provider unavailable", "The AI provider is unavailable.",
                request, List.of());
    }

    @ExceptionHandler(ProviderTimeoutException.class)
    public ResponseEntity<ProblemDetails> handleTimeout(
            ProviderTimeoutException exception,
            HttpServletRequest request) {
        return problem(HttpStatus.GATEWAY_TIMEOUT, "MODEL_PROVIDER_TIMEOUT",
                "Provider timeout", "The AI provider did not respond in time.",
                request, List.of());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ProblemDetails> handleIllegalArgument(
            IllegalArgumentException exception,
            HttpServletRequest request) {
        return problem(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR",
                "Invalid expense categorization request",
                "One or more required fields are invalid.",
                request, List.of());
    }

    @ExceptionHandler(ProviderConfigurationException.class)
    public ResponseEntity<ProblemDetails> handleProviderConfiguration(
            ProviderConfigurationException exception,
            HttpServletRequest request) {
        return problem(HttpStatus.BAD_GATEWAY, "PROVIDER_CONFIGURATION_ERROR",
                "Provider configuration invalid", "The AI provider is not configured.",
                request, List.of());
    }

    private ResponseEntity<ProblemDetails> problem(
            HttpStatus status,
            String code,
            String title,
            String detail,
            HttpServletRequest request,
            List<ProblemDetails.FieldErrorDetail> fieldErrors) {
        ProblemDetails body = new ProblemDetails(
                "about:blank",
                title,
                status.value(),
                detail,
                request.getRequestURI(),
                code,
                fieldErrors.isEmpty() ? null : fieldErrors);
        return ResponseEntity.status(status)
                .contentType(MediaType.parseMediaType("application/problem+json"))
                .body(body);
    }
}
