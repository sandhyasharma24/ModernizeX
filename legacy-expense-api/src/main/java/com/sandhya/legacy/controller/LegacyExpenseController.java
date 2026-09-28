package com.sandhya.legacy.controller;

import com.sandhya.legacy.entity.Expense;
import com.sandhya.legacy.enums.ExpenseCategory;
import com.sandhya.legacy.enums.ExpenseStatus;
import com.sandhya.legacy.service.ExpenseService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/legacy/expenses")
public class LegacyExpenseController {

    // INTENTIONAL SMELL 4: Hard-coded approval threshold in code
    private static final double APPROVAL_THRESHOLD = 1000.00;

    private final ExpenseService expenseService;

    public LegacyExpenseController(ExpenseService expenseService) {
        this.expenseService = expenseService;
    }

    // GET /legacy/expenses/{id}
    // INTENTIONAL SMELL 2: Returns raw entity directly
    @GetMapping("/{id}")
    public ResponseEntity<?> getExpenseById(@PathVariable Long id) {
        Optional<Expense> exp = expenseService.findById(id);
        if (exp.isEmpty()) {
            // INTENTIONAL SMELL 6: Returns 404 with plain string instead of structured JSON error
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Expense not found");
        }
        return ResponseEntity.ok(exp.get());
    }

    // GET /legacy/expenses
    @GetMapping
    public ResponseEntity<List<Expense>> getAllExpenses() {
        return ResponseEntity.ok(expenseService.findAll());
    }

    // POST /legacy/expenses
    // INTENTIONAL SMELL 3 & 11: Manual validation, inconsistent JSON payload field names (emp_id, cat, amt)
    @PostMapping
    public ResponseEntity<?> createExpense(@RequestBody Map<String, Object> payload) {
        // INTENTIONAL SMELL 3: Manual validation logic
        if (!payload.containsKey("emp_id") || payload.get("emp_id") == null || payload.get("emp_id").toString().isBlank()) {
            Map<String, String> err = new HashMap<>();
            err.put("error", "Employee ID (emp_id) is required");
            return ResponseEntity.badRequest().body(err);
        }

        if (!payload.containsKey("amt") || payload.get("amt") == null) {
            Map<String, String> err = new HashMap<>();
            err.put("error", "Amount (amt) is required");
            return ResponseEntity.badRequest().body(err);
        }

        double amtVal;
        try {
            amtVal = Double.parseDouble(payload.get("amt").toString());
        } catch (Exception e) {
            Map<String, String> err = new HashMap<>();
            err.put("error", "Invalid numeric amount");
            return ResponseEntity.badRequest().body(err);
        }

        // INTENTIONAL SMELL 5: Duplicated validation logic check
        if (amtVal <= 0) {
            Map<String, String> err = new HashMap<>();
            err.put("error", "Amount must be greater than zero");
            return ResponseEntity.badRequest().body(err);
        }

        String catStr = payload.containsKey("cat") ? payload.get("cat").toString() : "OTHER";
        ExpenseCategory cat;
        try {
            cat = ExpenseCategory.valueOf(catStr.toUpperCase());
        } catch (Exception e) {
            cat = ExpenseCategory.OTHER;
        }

        String currency = payload.containsKey("currency") ? payload.get("currency").toString() : "USD";
        String description = payload.containsKey("description") ? payload.get("description").toString() : "";

        Expense expense = Expense.builder()
                .employeeId(payload.get("emp_id").toString())
                .category(cat)
                .amount(BigDecimal.valueOf(amtVal))
                .currency(currency)
                .description(description)
                .status(ExpenseStatus.SUBMITTED)
                .submittedAt(LocalDateTime.now())
                .build();

        // INTENTIONAL SMELL 1: Business logic inside controller
        if (amtVal > APPROVAL_THRESHOLD) {
            expenseService.notifyManager(expense.getEmployeeId(), "High-value expense submitted requiring manager approval");
        }

        Expense saved = expenseService.save(expense);

        // INTENTIONAL SMELL 2: Custom wrapper map instead of standard DTO
        Map<String, Object> result = new HashMap<>();
        result.put("status", "SUCCESS");
        result.put("data", saved);
        return ResponseEntity.status(HttpStatus.CREATED).body(result);
    }

    // PUT /legacy/expenses/{id}
    @PutMapping("/{id}")
    public ResponseEntity<?> updateExpense(@PathVariable Long id, @RequestBody Map<String, Object> payload) {
        Optional<Expense> existingOpt = expenseService.findById(id);
        if (existingOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Expense not found");
        }

        Expense expense = existingOpt.get();

        // INTENTIONAL SMELL 1: Business rule enforced inside controller
        if (expense.getStatus() == ExpenseStatus.APPROVED) {
            Map<String, String> err = new HashMap<>();
            err.put("error", "Approved expenses cannot be modified");
            // INTENTIONAL SMELL 6: Inconsistent HTTP status: 200 OK with error body
            return ResponseEntity.ok(err);
        }

        if (payload.containsKey("amt")) {
            double amtVal = Double.parseDouble(payload.get("amt").toString());
            // INTENTIONAL SMELL 5: Duplicated validation logic check again
            if (amtVal <= 0) {
                Map<String, String> err = new HashMap<>();
                err.put("error", "Amount must be greater than zero");
                return ResponseEntity.badRequest().body(err);
            }
            expense.setAmount(BigDecimal.valueOf(amtVal));
        }

        if (payload.containsKey("description")) {
            expense.setDescription(payload.get("description").toString());
        }

        Expense updated = expenseService.save(expense);
        return ResponseEntity.ok(updated);
    }

    // PUT /legacy/expenses/{id}/approve
    @PutMapping("/{id}/approve")
    public ResponseEntity<?> approveExpense(@PathVariable Long id) {
        Optional<Expense> existingOpt = expenseService.findById(id);
        if (existingOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Expense not found");
        }

        Expense expense = existingOpt.get();

        // INTENTIONAL SMELL 1: Business logic inside controller
        if (expense.getStatus() == ExpenseStatus.REJECTED) {
            Map<String, String> err = new HashMap<>();
            err.put("error", "Rejected expenses cannot be approved");
            // INTENTIONAL SMELL 6: Returns 200 OK with error payload
            return ResponseEntity.ok(err);
        }

        expense.setStatus(ExpenseStatus.APPROVED);
        expense.setApprovedAt(LocalDateTime.now());
        Expense saved = expenseService.save(expense);

        Map<String, Object> resp = new HashMap<>();
        resp.put("message", "Expense approved successfully");
        resp.put("expense", saved);
        return ResponseEntity.ok(resp);
    }

    // PUT /legacy/expenses/{id}/reject
    @PutMapping("/{id}/reject")
    public ResponseEntity<?> rejectExpense(@PathVariable Long id) {
        Optional<Expense> existingOpt = expenseService.findById(id);
        if (existingOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Expense not found");
        }

        Expense expense = existingOpt.get();
        expense.setStatus(ExpenseStatus.REJECTED);
        Expense saved = expenseService.save(expense);

        Map<String, Object> resp = new HashMap<>();
        resp.put("message", "Expense rejected");
        resp.put("expense", saved);
        return ResponseEntity.ok(resp);
    }

    // DELETE /legacy/expenses/{id}
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteExpense(@PathVariable Long id) {
        Optional<Expense> existingOpt = expenseService.findById(id);
        if (existingOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Expense not found");
        }

        expenseService.deleteById(id);
        Map<String, String> resp = new HashMap<>();
        resp.put("message", "Expense deleted");
        return ResponseEntity.ok(resp);
    }
}
