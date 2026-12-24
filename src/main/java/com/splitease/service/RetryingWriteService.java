package com.splitease.service;

import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;

import com.splitease.dto.CreateExpenseRequest;
import com.splitease.dto.ExpenseResponse;
import com.splitease.dto.RecordSettlementRequest;
import com.splitease.dto.SettlementResponse;

@Service
public class RetryingWriteService {
    public final ExpenseService expenseService;
    public final SettlementService settlementService;
    
    public RetryingWriteService(ExpenseService expenseService, SettlementService settlementService) {
        this.expenseService = expenseService;
        this.settlementService = settlementService;
    }

    @Retryable(retryFor = ConcurrencyFailureException.class, maxAttempts = 4, 
backoff = @Backoff(delay = 20, multiplier = 2, random=true))
    public ExpenseResponse createExpense(Long groupId, CreateExpenseRequest request) {
        return expenseService.createExpense(groupId, request);
    }

    @Retryable(retryFor = ConcurrencyFailureException.class, maxAttempts = 4, 
backoff = @Backoff(delay = 20, multiplier = 2, random=true))
    public Long deleteExpense(Long expenseId) {
        return expenseService.deleteExpense(expenseId);
    }

    @Retryable(retryFor = ConcurrencyFailureException.class, maxAttempts = 4, 
backoff = @Backoff(delay = 20, multiplier = 2, random=true))
    public SettlementResponse recordSettlement(Long groupId, RecordSettlementRequest request) {
        return settlementService.recordSettlement(groupId, request);
    }
        
}
