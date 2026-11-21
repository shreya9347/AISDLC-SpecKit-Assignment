package com.example.expensesplitter.controller;

import com.example.expensesplitter.dto.EqualSplitRequest;
import com.example.expensesplitter.dto.PercentageSplitRequest;
import com.example.expensesplitter.dto.SplitResponse;
import com.example.expensesplitter.service.ExpenseSplitService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/split")
public class ExpenseSplitController {

    private final ExpenseSplitService expenseSplitService;

    public ExpenseSplitController(ExpenseSplitService expenseSplitService) {
        this.expenseSplitService = expenseSplitService;
    }

    @PostMapping("/equal")
    public SplitResponse splitEqually(@Valid @RequestBody EqualSplitRequest request) {
        return expenseSplitService.splitEqual(request);
    }

    @PostMapping("/percentage")
    public SplitResponse splitByPercentage(@Valid @RequestBody PercentageSplitRequest request) {
        return expenseSplitService.splitByPercentage(request);
    }
}
