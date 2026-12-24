package com.splitease.dto;

import com.splitease.model.SplitType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.Setter;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
public class CreateExpenseRequest {
    @NotNull
    private Long paidBy;

    @NotNull
    @Positive
    @Digits(integer=10, fraction=2)
    private BigDecimal amount;

    @NotBlank
    private String description;

    @NotNull
    private SplitType splitType;

    @NotEmpty
    @Valid
    private List<SplitInput> splits; //user ids to split among people
}
