package com.sandhya.ModernizeX.controller;

import com.sandhya.ModernizeX.dto.ModernExpenseRequest;
import com.sandhya.ModernizeX.dto.ModernExpenseResponse;
import com.sandhya.ModernizeX.service.ModernExpenseService;
import jakarta.validation.Valid;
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

import java.util.List;

@RestController
@RequestMapping("/api/v1/expenses")
public class ModernExpenseController {

    private final ModernExpenseService modernExpenseService;

    public ModernExpenseController(ModernExpenseService modernExpenseService) {
        this.modernExpenseService = modernExpenseService;
    }

    @PostMapping
    public ResponseEntity<ModernExpenseResponse> createExpense(@Valid @RequestBody ModernExpenseRequest request) {
        ModernExpenseResponse response = modernExpenseService.createExpense(request);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @GetMapping
    public ResponseEntity<List<ModernExpenseResponse>> getAllExpenses() {
        return ResponseEntity.ok(modernExpenseService.getAllExpenses());
    }

    @GetMapping("/{id}")
    public ResponseEntity<ModernExpenseResponse> getExpenseById(@PathVariable Long id) {
        return ResponseEntity.ok(modernExpenseService.getExpenseById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ModernExpenseResponse> updateExpense(@PathVariable Long id, @Valid @RequestBody ModernExpenseRequest request) {
        return ResponseEntity.ok(modernExpenseService.updateExpense(id, request));
    }

    @PutMapping("/{id}/approve")
    public ResponseEntity<ModernExpenseResponse> approveExpense(@PathVariable Long id) {
        return ResponseEntity.ok(modernExpenseService.approveExpense(id));
    }

    @PutMapping("/{id}/reject")
    public ResponseEntity<ModernExpenseResponse> rejectExpense(@PathVariable Long id) {
        return ResponseEntity.ok(modernExpenseService.rejectExpense(id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteExpense(@PathVariable Long id) {
        modernExpenseService.deleteExpense(id);
        return ResponseEntity.noContent().build();
    }
}
