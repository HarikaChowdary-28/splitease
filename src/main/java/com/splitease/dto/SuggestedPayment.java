package com.splitease.dto;

import java.math.BigDecimal;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class SuggestedPayment {
    private Long fromUserId;
    private Long toUserId;
    private String fromUserName;
    private String toUserName;
    private BigDecimal amount;

}
