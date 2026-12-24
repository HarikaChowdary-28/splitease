package com.splitease.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class SplitInput {
    @NotNull
    private Long userId;

    @Digits(integer = 10, fraction=2)
    private BigDecimal value;
}
