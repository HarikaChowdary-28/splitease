package com.splitease.dto;

import java.math.BigDecimal;
import java.time.Instant;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class SettlementResponse {
    private Long id;
    private Long groupId;
    private Long fromUserId;
    private Long toUserId;
    private BigDecimal amount;
    private Instant createdAt;
}
