package com.sandhya.ModernizeX.dto;

import com.sandhya.ModernizeX.entity.ModernExpense;
import com.sandhya.ModernizeX.enums.ExpenseCategory;
import com.sandhya.ModernizeX.enums.ExpenseStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ModernExpenseResponse(
    Long id,
    String employeeId,
    ExpenseCategory category,
    BigDecimal amount,
    String currency,
    String description,
    ExpenseStatus status,
    LocalDateTime submittedAt,
    LocalDateTime approvedAt
) {
    public static ModernExpenseResponse fromEntity(ModernExpense entity) {
        return new ModernExpenseResponse(
            entity.getId(),
            entity.getEmployeeId(),
            entity.getCategory(),
            entity.getAmount(),
            entity.getCurrency(),
            entity.getDescription(),
            entity.getStatus(),
            entity.getSubmittedAt(),
            entity.getApprovedAt()
        );
    }
}
