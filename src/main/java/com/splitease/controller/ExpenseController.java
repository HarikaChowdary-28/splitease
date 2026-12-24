package com.splitease.controller;

import com.splitease.dto.ExpenseResponse;
import com.splitease.service.ExpenseService;
import com.splitease.service.RetryingWriteService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/expenses")
public class ExpenseController {
    private final ExpenseService expenseService;
    private final RetryingWriteService retryingWriteService;
    public ExpenseController(ExpenseService expenseService, RetryingWriteService retryingWriteService) {
        this.expenseService=expenseService;
        this.retryingWriteService = retryingWriteService;
    }

    @GetMapping("/{id}")
    public ResponseEntity<ExpenseResponse> getExpense(@PathVariable Long id){
        ExpenseResponse response= expenseService.getExpense(id);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteExpense(@PathVariable Long id){
        retryingWriteService.deleteExpense(id);
        return ResponseEntity.noContent().build(); //204 no content
    }
}
