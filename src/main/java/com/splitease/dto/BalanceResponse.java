package com.splitease.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
public class BalanceResponse {
    private Long userId;
    private String userName;
    private BigDecimal balance;  //+ is owed money, - owes money.
}
