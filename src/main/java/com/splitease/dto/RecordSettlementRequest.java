package com.splitease.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class RecordSettlementRequest {
    @NotNull private Long fromUserId;
    @NotNull private Long toUserId;

    @NotNull
    @Positive
    @Digits(integer=10, fraction=2)
    private BigDecimal amount;
    
}
