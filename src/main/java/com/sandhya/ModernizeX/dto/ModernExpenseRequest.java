package com.sandhya.ModernizeX.dto;

import com.sandhya.ModernizeX.enums.ExpenseCategory;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record ModernExpenseRequest(
    @NotBlank(message = "Employee ID is required")
    String employeeId,

    @NotNull(message = "Category is required")
    ExpenseCategory category,

    @NotNull(message = "Amount is required")
    @Positive(message = "Amount must be greater than zero")
    BigDecimal amount,

    String currency,
    String description
) {}
