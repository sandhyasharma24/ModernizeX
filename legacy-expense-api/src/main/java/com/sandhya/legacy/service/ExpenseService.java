package com.sandhya.legacy.service;

import com.sandhya.legacy.entity.Expense;
import com.sandhya.legacy.repository.ExpenseRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Service
public class ExpenseService {

    // INTENTIONAL SMELL 10: Embedded configuration value for exchange rate
    private static final double USD_TO_EUR_RATE = 0.92;

    private final ExpenseRepository expenseRepository;

    public ExpenseService(ExpenseRepository expenseRepository) {
        this.expenseRepository = expenseRepository;
    }

    public Expense save(Expense expense) {
        // INTENTIONAL SMELL 8: Service handles audit logging directly inside persistence method
        System.out.println("[AUDIT LOG] Saving expense for employee: " + expense.getEmployeeId() + " amount: " + expense.getAmount());
        return expenseRepository.save(expense);
    }

    public Optional<Expense> findById(Long id) {
        return expenseRepository.findById(id);
    }

    public List<Expense> findAll() {
        return expenseRepository.findAll();
    }

    public void deleteById(Long id) {
        System.out.println("[AUDIT LOG] Deleting expense id: " + id);
        expenseRepository.deleteById(id);
    }

    // INTENTIONAL SMELL 8: Embedded utility method in service layer
    public BigDecimal convertUsdToEur(BigDecimal usdAmount) {
        if (usdAmount == null) return BigDecimal.ZERO;
        return usdAmount.multiply(BigDecimal.valueOf(USD_TO_EUR_RATE));
    }

    // INTENTIONAL SMELL 8: Notification simulation mixed with business service
    public void notifyManager(String empId, String message) {
        System.out.println("[NOTIFICATION SERVICE] Sending email to manager of " + empId + ": " + message);
    }
}
