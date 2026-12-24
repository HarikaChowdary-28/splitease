package com.splitease.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.splitease.dto.BalanceResponse;
import com.splitease.dto.RecordSettlementRequest;
import com.splitease.dto.SettlementResponse;
import com.splitease.dto.SuggestedPayment;
import com.splitease.exception.BadRequestException;
import com.splitease.exception.NotFoundException;
import com.splitease.model.Group;
import com.splitease.model.Membership;
import com.splitease.model.Settlement;
import com.splitease.repository.GroupRepository;
import com.splitease.repository.MembershipRepository;
import com.splitease.repository.SettlementRepository;

@Service
public class SettlementService {
    private final BalanceService balanceService;
    private final GroupRepository groupRepository;
    private final MembershipRepository membershipRepository;
    private final SettlementRepository settlementRepository;
    public SettlementService(BalanceService balanceService, GroupRepository groupRepository, MembershipRepository membershipRepository, SettlementRepository settlementRepository) {
        this.balanceService = balanceService;
        this.groupRepository = groupRepository;
        this.membershipRepository = membershipRepository;
        this.settlementRepository = settlementRepository;
    }

    //goes thru balanceservice(another bean) to get balances for a group and then simplifies them into transfers
    public List<SuggestedPayment> suggestPayments(Long groupId) {
        Map<Long, BigDecimal> balances = new HashMap<>();
        Map<Long, String> userNames = new HashMap<>();
        for(BalanceResponse b : balanceService.getGroupBalances(groupId)) {
            balances.put(b.getUserId(), b.getBalance());
            userNames.put(b.getUserId(), b.getUserName());
        }
        List<SuggestedPayment> result = new ArrayList<>();
        for(DebtSimplifier.Transfer t : DebtSimplifier.simplify(balances)) {
            SuggestedPayment sp = new SuggestedPayment();
            sp.setFromUserId(t.fromUserId());
            sp.setToUserId(t.toUserId());
            sp.setAmount(t.amount());
            sp.setFromUserName(userNames.get(t.fromUserId()));
            sp.setToUserName(userNames.get(t.toUserId()));
            result.add(sp);
        }
        return result;
    }

    //call through RetryingWriteService , like expense writes(it changes balances too)
    @Transactional
    public SettlementResponse recordSettlement(Long groupId, RecordSettlementRequest request) {
        if(request.getFromUserId().equals(request.getToUserId())) {
            throw new BadRequestException("A member cannot settle with themselves.");
        }
        Group group = groupRepository.findById(groupId).orElseThrow(() -> new NotFoundException("Group not found: " + groupId));

        Membership from=null, to=null;
        for(Membership m : membershipRepository.findByGroupIdWithUser(groupId)) {
            if(Long.valueOf(m.getUser().getId()).equals(request.getFromUserId())) {
                from = m;
            }
            if(Long.valueOf(m.getUser().getId()).equals(request.getToUserId())) {
                to = m;
            }
        }
        if(from==null) {
            throw new BadRequestException("Both users must be members of the group."+ "User" + request.getFromUserId() + " is not a member of group" + groupId);
        }
        if(to==null) {
            throw new BadRequestException("Both users must be members of the group."+ "User" + request.getToUserId() + " is not a member of group" + groupId);
        }

        from.credit(request.getAmount()); // the payer owes less now
        to.debit(request.getAmount()); // the receiver is owed less now

        Settlement settlement = new Settlement();
        settlement.setGroup(group);
        settlement.setFromUser(from.getUser());
        settlement.setToUser(to.getUser());
        settlement.setAmount(request.getAmount());
        Settlement saved = settlementRepository.save(settlement);

        SettlementResponse settlementResponse = new SettlementResponse();
        settlementResponse.setId(saved.getId()); 
        settlementResponse.setGroupId(groupId);
        settlementResponse.setFromUserId(from.getUser().getId());
        settlementResponse.setToUserId(to.getUser().getId());
        settlementResponse.setAmount(request.getAmount());
        settlementResponse.setCreatedAt(saved.getCreatedAt());   
        return settlementResponse;
    }
}
