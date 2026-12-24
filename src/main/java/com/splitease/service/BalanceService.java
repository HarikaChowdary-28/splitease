package com.splitease.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.lang.NonNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.splitease.repository.GroupRepository;
import com.splitease.repository.MembershipRepository;
import com.splitease.dto.BalanceResponse;
import com.splitease.exception.NotFoundException;
import com.splitease.model.Membership;

@Service
public class BalanceService {
    private final GroupRepository groupRepository;
    private final MembershipRepository membershipRepository;

    public BalanceService(GroupRepository groupRepository, MembershipRepository membershipRepository) {
        this.groupRepository = groupRepository;
        this.membershipRepository = membershipRepository;
    }

    @Transactional(readOnly = true)
    public List<BalanceResponse> getGroupBalances(@NonNull Long groupId) {
        // Check if the group exists
        if (!groupRepository.existsById(groupId)) {
            throw new NotFoundException("Group not found with id: " + groupId);
        }

        List<BalanceResponse> result= new ArrayList<>();
        for(Membership m: membershipRepository.findByGroupIdWithUser(groupId)){
            BalanceResponse balanceResponse= new BalanceResponse();
            balanceResponse.setUserId(m.getUser().getId());
            balanceResponse.setUserName(m.getUser().getName());
            balanceResponse.setBalance(m.getBalance());
            result.add(balanceResponse);
        }

        // Fetch balances for the group
        return result;
    }
}
