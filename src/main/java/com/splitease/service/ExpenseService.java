package com.splitease.service;

import com.splitease.dto.CreateExpenseRequest;
import com.splitease.dto.ExpenseResponse;
import com.splitease.dto.ShareResponse;
import com.splitease.dto.SplitInput;
import com.splitease.exception.BadRequestException;
import com.splitease.exception.NotFoundException;
import com.splitease.model.*;
import com.splitease.repository.GroupRepository;
import com.splitease.repository.UserRepository;
import com.splitease.repository.ExpenseRepository;
import com.splitease.repository.MembershipRepository;

import org.springframework.transaction.annotation.Transactional;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.List;

@Service
public class ExpenseService {
    private final ExpenseRepository expenseRepository;
    private final GroupRepository groupRepository;
    private final MembershipRepository membershipRepository;

    public ExpenseService(ExpenseRepository expenseRepository, UserRepository userRepository, GroupRepository groupRepository, MembershipRepository membershipRepository){
        this.expenseRepository=expenseRepository;
        this.groupRepository=groupRepository;
        this.membershipRepository=membershipRepository;
    }

    //the expense, its shares and all balance changes commit together or none do. ACID prop's.
    @Transactional
    public ExpenseResponse createExpense(Long groupId, CreateExpenseRequest request){
        // get group and payer
        Group group=groupRepository.findById(groupId).orElseThrow(()->new NotFoundException("Group not found: " +groupId));

        //all members of the group, keyed by userId for easy lookup
        Map<Long, Membership> members=membersByUserId(groupId);
        Membership payer= requireMember(members, request.getPaidBy(), groupId);

        //build the expense
        Expense expense=new Expense();
        expense.setGroup(group);
        expense.setPaidBy(payer.getUser());
        expense.setDescription(request.getDescription());
        expense.setAmount(request.getAmount());
        expense.setSplitType(request.getSplitType());

        List<ExpenseShare> shares=buildShares(expense, request, members, groupId);
        expense.getShares().addAll(shares);

        //balances: the payer is owed the full amount, each share holder owes their share.
        //each changed membership gets its @version bumped when transaction commits.
        payer.credit(expense.getAmount());
        for(ExpenseShare share: shares){
            members.get(share.getUser().getId()).debit(share.getShareAmount());
        }
        //save once
        Expense saved=expenseRepository.save(expense);

        //entity->DTO
        return toResponse(saved);
    }
    //split logic
    private List<ExpenseShare> buildShares(Expense expense, CreateExpenseRequest request, Map<Long, Membership> members, Long groupId){
        List<SplitInput> splits=request.getSplits();

        //1. compute the rupee amount for each person based on split type
        List<BigDecimal> amounts=switch (request.getSplitType()){
            case EQUAL -> splitEqually(request.getAmount(), splits.size());
            case EXACT -> splitExact(request.getAmount(), splits);
            case PERCENT -> splitPercent(request.getAmount(), splits);
        };

        //2. turn each (user, amount) into an expenseshare linked to expense
        List<ExpenseShare> shares=new ArrayList<>();
        for(int i=0; i<splits.size(); i++){
            //must be a member of this group to be part of the split
            Membership member=requireMember(members, splits.get(i).getUserId(), groupId);

            ExpenseShare share=new ExpenseShare();
            share.setExpense(expense);
            share.setUser(member.getUser());
            share.setShareAmount(amounts.get(i));
            shares.add(share);
        }
        return shares;
    }

    private List<BigDecimal> splitEqually(@NotNull @Positive BigDecimal amount, int n) {
        BigDecimal each=amount.divide(BigDecimal.valueOf(n), 2, RoundingMode.DOWN);
        List<BigDecimal> result=new ArrayList<>();
        BigDecimal running=BigDecimal.ZERO;
        for (int i=0; i<n; i++){
            result.add(each);
            running=running.add(each);
        }
        //add the leftover paisa to the last guy so total matches the exact amount.
        BigDecimal leftOver=amount.subtract(running);
        result.set(n-1, result.get(n-1).add(leftOver));
        return result;
    }

    private List<BigDecimal> splitExact(BigDecimal amount, List<SplitInput> splits) {
        List<BigDecimal> result=new ArrayList<>();
        BigDecimal sum=BigDecimal.ZERO;
        for (SplitInput s: splits){
            if(s.getValue()==null){
                throw new BadRequestException("Each split needs a value (amount) for exact split");
            }
            result.add(s.getValue());
            sum=sum.add(s.getValue());
        }
        if(sum.compareTo(amount)!=0){
            throw new BadRequestException("Exact shares mush sum to "+amount+"but summed to "+sum);
        }
        return result;
    }

    private List<BigDecimal> splitPercent(BigDecimal amount, List<SplitInput> splits) {
        BigDecimal pctSum=BigDecimal.ZERO;
        for (SplitInput s: splits){
            if(s.getValue()==null){
                throw new BadRequestException("Each split needs a value (percentage) for percent split");
            }
            pctSum=pctSum.add(s.getValue());
        }
        if(pctSum.compareTo(BigDecimal.valueOf(100))!=0){
            throw new BadRequestException("Percentages must sum to 100 but summed to "+pctSum);
        }
        List<BigDecimal> result=new ArrayList<>();
        BigDecimal running=BigDecimal.ZERO;
        for (SplitInput s:splits){
            BigDecimal share=amount.multiply(s.getValue()).divide(BigDecimal.valueOf(100), 2, RoundingMode.DOWN);
            result.add(share);
            running=running.add(share);
        }
        BigDecimal leftOver=amount.subtract(running);
        result.set(result.size()-1, result.get(result.size() -1).add(leftOver));
        return result;
    }

    //list all expenses in a group
    @Transactional(readOnly = true)
    public List<ExpenseResponse> listGroupExpenses(Long groupId){
        //verify if the group exists (send 404 if not)
        groupRepository.findById(groupId).orElseThrow(()->new NotFoundException("Group not found: "+groupId));
        List<Expense> expenses=expenseRepository.findByGroupId(groupId);

        List<ExpenseResponse> result=new ArrayList<>();
        for(Expense e: expenses){
            result.add(toResponse(e));
        }
        return result;
    }

    //view one expense
    @Transactional(readOnly = true)
    public ExpenseResponse getExpense(Long id){
        Expense expense=expenseRepository.findById(id).orElseThrow(()->new NotFoundException("Expense not found: "+id));
        return toResponse(expense);
    }

    //delete one expense(its shares go with it via cascade)
    //returns the groupId
    @Transactional
    public Long deleteExpense(Long id){
        Expense expense=expenseRepository.findById(id).orElseThrow(()->new NotFoundException("Expense not found: "+id));
        Long groupId=expense.getGroup().getId();
        Map<Long, Membership> members=membersByUserId(groupId);
        requireMember(members, expense.getPaidBy().getId(), groupId).debit(expense.getAmount());
        for(ExpenseShare share: expense.getShares()){
            requireMember(members, share.getUser().getId(), groupId).credit(share.getShareAmount());
        }


        expenseRepository.delete(expense);
        return groupId;
    }

    private Map<Long, Membership> membersByUserId(Long groupId){
        Map<Long, Membership> members=new HashMap<>();
        for(Membership m: membershipRepository.findByGroupIdWithUser(groupId)){
            members.put(m.getUser().getId(), m);
        }
        return members;
    }

    private Membership requireMember(Map<Long, Membership> members, Long userId, Long groupId){
        Membership m=members.get(userId);
        if(m==null){
            throw new BadRequestException("User "+userId+" is not a member of group "+groupId);
        }
        return m;
    }

    //entity -> DTO conversion
    private ExpenseResponse toResponse(Expense e){
        ExpenseResponse resp=new ExpenseResponse();
        resp.setId(e.getId());
        resp.setGroupId(e.getGroup().getId());
        resp.setPaidById(e.getPaidBy().getId());
        resp.setDescription(e.getDescription());
        resp.setPaidByName(e.getPaidBy().getName());
        resp.setAmount(e.getAmount());
        resp.setDescription(e.getDescription());
        resp.setSplitType(e.getSplitType());
        resp.setCreatedAt(e.getCreatedAt());

        List<ShareResponse> shareResponses=new ArrayList<>();
        for(ExpenseShare share: e.getShares()){
            ShareResponse sr=new ShareResponse();
            sr.setUserId(share.getUser().getId());
            sr.setUserName(share.getUser().getName());
            sr.setShareAmount(share.getShareAmount());
            shareResponses.add(sr);
        }
        resp.setShares(shareResponses);
        return resp;
    }
}
