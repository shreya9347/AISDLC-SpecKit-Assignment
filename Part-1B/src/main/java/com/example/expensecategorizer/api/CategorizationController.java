package com.example.expensecategorizer.api;

import com.example.expensecategorizer.api.dto.CategorizationResponse;
import com.example.expensecategorizer.api.dto.ExpenseCategorizationRequest;
import com.example.expensecategorizer.service.CategorizationService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/expenses")
public class CategorizationController {

    private final CategorizationService categorizationService;

    public CategorizationController(CategorizationService categorizationService) {
        this.categorizationService = categorizationService;
    }

    @PostMapping("/categorize")
    public ResponseEntity<CategorizationResponse> categorize(
            @Valid @RequestBody ExpenseCategorizationRequest request) {
        return ResponseEntity.ok(categorizationService.categorize(request));
    }
}
