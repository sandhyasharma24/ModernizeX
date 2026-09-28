package com.sandhya.ModernizeX.service;

import com.sandhya.ModernizeX.dto.ModernExpenseRequest;
import com.sandhya.ModernizeX.dto.ModernExpenseResponse;
import com.sandhya.ModernizeX.entity.ModernExpense;
import com.sandhya.ModernizeX.enums.ExpenseStatus;
import com.sandhya.ModernizeX.exception.ResourceNotFoundException;
import com.sandhya.ModernizeX.repository.ModernExpenseRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class ModernExpenseService {

    private final ModernExpenseRepository modernExpenseRepository;
    private final BigDecimal approvalThreshold;

    public ModernExpenseService(ModernExpenseRepository modernExpenseRepository,
                                @Value("${app.expense.approval-threshold:1000.00}") BigDecimal approvalThreshold) {
        this.modernExpenseRepository = modernExpenseRepository;
        this.approvalThreshold = approvalThreshold;
    }

    @Transactional
    public ModernExpenseResponse createExpense(ModernExpenseRequest request) {
        ModernExpense expense = ModernExpense.builder()
                .employeeId(request.employeeId())
                .category(request.category())
                .amount(request.amount())
                .currency(request.currency() != null ? request.currency() : "USD")
                .description(request.description())
                .status(ExpenseStatus.SUBMITTED)
                .submittedAt(LocalDateTime.now())
                .build();

        ModernExpense saved = modernExpenseRepository.save(expense);
        return ModernExpenseResponse.fromEntity(saved);
    }

    @Transactional(readOnly = true)
    public ModernExpenseResponse getExpenseById(Long id) {
        ModernExpense expense = modernExpenseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Expense not found with id: " + id));
        return ModernExpenseResponse.fromEntity(expense);
    }

    @Transactional(readOnly = true)
    public List<ModernExpenseResponse> getAllExpenses() {
        return modernExpenseRepository.findAll().stream()
                .map(ModernExpenseResponse::fromEntity)
                .toList();
    }

    @Transactional
    public ModernExpenseResponse updateExpense(Long id, ModernExpenseRequest request) {
        ModernExpense expense = modernExpenseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Expense not found with id: " + id));

        if (expense.getStatus() == ExpenseStatus.APPROVED) {
            throw new IllegalStateException("Approved expenses cannot be modified");
        }

        expense.setCategory(request.category());
        expense.setAmount(request.amount());
        if (request.currency() != null) {
            expense.setCurrency(request.currency());
        }
        expense.setDescription(request.description());

        ModernExpense updated = modernExpenseRepository.save(expense);
        return ModernExpenseResponse.fromEntity(updated);
    }

    @Transactional
    public ModernExpenseResponse approveExpense(Long id) {
        ModernExpense expense = modernExpenseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Expense not found with id: " + id));

        if (expense.getStatus() == ExpenseStatus.REJECTED) {
            throw new IllegalStateException("Rejected expenses cannot be approved");
        }

        expense.setStatus(ExpenseStatus.APPROVED);
        expense.setApprovedAt(LocalDateTime.now());
        ModernExpense saved = modernExpenseRepository.save(expense);
        return ModernExpenseResponse.fromEntity(saved);
    }

    @Transactional
    public ModernExpenseResponse rejectExpense(Long id) {
        ModernExpense expense = modernExpenseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Expense not found with id: " + id));

        expense.setStatus(ExpenseStatus.REJECTED);
        ModernExpense saved = modernExpenseRepository.save(expense);
        return ModernExpenseResponse.fromEntity(saved);
    }

    @Transactional
    public void deleteExpense(Long id) {
        if (!modernExpenseRepository.existsById(id)) {
            throw new ResourceNotFoundException("Expense not found with id: " + id);
        }
        modernExpenseRepository.deleteById(id);
    }
}
