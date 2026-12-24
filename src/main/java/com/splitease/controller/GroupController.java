package com.splitease.controller;

import com.splitease.dto.*;
import com.splitease.service.BalanceService;
import com.splitease.service.ExpenseService;
import com.splitease.service.GroupService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.splitease.dto.AddMemberRequest;
import com.splitease.dto.MembershipResponse;
import com.splitease.service.MembershipService;
import com.splitease.service.RetryingWriteService;
import com.splitease.service.SettlementService;
import com.splitease.dto.ExpenseResponse;
import com.splitease.dto.CreateExpenseRequest;

import java.util.List;

@RestController
@RequestMapping("/api/groups")
public class GroupController {
    private final GroupService groupService;
    private final MembershipService membershipService;
    private final ExpenseService expenseService;
    private final RetryingWriteService retryingWriteService;
    private final BalanceService balanceService;
    private final SettlementService settlementService;
    public GroupController(GroupService groupService, MembershipService membershipService, ExpenseService expenseService, RetryingWriteService retryingWriteService, BalanceService balanceService, SettlementService settlementService) {
        this.groupService=groupService;
        this.membershipService=membershipService;
        this.expenseService = expenseService;
        this.retryingWriteService = retryingWriteService;
        this.balanceService = balanceService;
        this.settlementService = settlementService;
    }
    @PostMapping
    public ResponseEntity<GroupResponse> createGroup(@Valid @RequestBody CreateGroupRequest request){
        GroupResponse response= groupService.createGroup(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
    @GetMapping("/{id}")
    public ResponseEntity<GroupResponse> getGroup(@PathVariable Long id){
        GroupResponse response= groupService.getGroup(id);
        return ResponseEntity.ok(response);
    }
    @PostMapping("/{id}/members")
    public ResponseEntity<MembershipResponse> addMember(@PathVariable Long id, @Valid @RequestBody AddMemberRequest request){
        MembershipResponse response=membershipService.addMember(id, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{id}/expenses")
    public ResponseEntity<List<ExpenseResponse>> listGroupExpenses(@PathVariable Long id){
        List<ExpenseResponse> expenses=expenseService.listGroupExpenses(id);
        return ResponseEntity.ok(expenses);
    }
    @PostMapping("/{id}/expenses")
    public ResponseEntity<ExpenseResponse> createExpense(@PathVariable Long id, @Valid @RequestBody CreateExpenseRequest request){
        ExpenseResponse response=retryingWriteService.createExpense(id, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
    @GetMapping("/{id}/balances")
    public ResponseEntity<List<BalanceResponse>> getBalances(@PathVariable Long id){
        return ResponseEntity.ok(balanceService.getGroupBalances(id));
    }
    @GetMapping("/{id}/settlements")
    public ResponseEntity<List<SuggestedPayment>> suggestSettlements(@PathVariable Long id){
        return ResponseEntity.ok(settlementService.suggestPayments(id));
    }
    @PostMapping("/{id}/settlements")
    public ResponseEntity<SettlementResponse> recordSettlement(@PathVariable Long id, @Valid @RequestBody RecordSettlementRequest request){
        return ResponseEntity.status(HttpStatus.CREATED).body(retryingWriteService.recordSettlement(id, request));
    }
}
