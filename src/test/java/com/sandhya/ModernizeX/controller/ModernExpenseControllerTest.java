package com.sandhya.ModernizeX.controller;

import com.sandhya.ModernizeX.config.SecurityConfig;
import com.sandhya.ModernizeX.dto.ModernExpenseRequest;
import com.sandhya.ModernizeX.dto.ModernExpenseResponse;
import com.sandhya.ModernizeX.enums.ExpenseCategory;
import com.sandhya.ModernizeX.enums.ExpenseStatus;
import com.sandhya.ModernizeX.exception.GlobalExceptionHandler;
import com.sandhya.ModernizeX.service.ModernExpenseService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ModernExpenseController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class ModernExpenseControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ModernExpenseService modernExpenseService;

    @Test
    @WithMockUser(roles = "ANALYST")
    void createExpense_withValidPayload_shouldReturn201Created() throws Exception {
        ModernExpenseRequest request = new ModernExpenseRequest(
                "EMP-101",
                ExpenseCategory.TRAVEL,
                BigDecimal.valueOf(250.00),
                "USD",
                "Flight to conference"
        );

        ModernExpenseResponse response = new ModernExpenseResponse(
                1L,
                "EMP-101",
                ExpenseCategory.TRAVEL,
                BigDecimal.valueOf(250.00),
                "USD",
                "Flight to conference",
                ExpenseStatus.SUBMITTED,
                LocalDateTime.now(),
                null
        );

        when(modernExpenseService.createExpense(any(ModernExpenseRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/v1/expenses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.employeeId").value("EMP-101"))
                .andExpect(jsonPath("$.category").value("TRAVEL"))
                .andExpect(jsonPath("$.amount").value(250.00));
    }

    @Test
    @WithMockUser(roles = "ANALYST")
    void createExpense_withZeroAmount_shouldReturn400BadRequest() throws Exception {
        ModernExpenseRequest invalidRequest = new ModernExpenseRequest(
                "EMP-101",
                ExpenseCategory.MEALS,
                BigDecimal.ZERO, // zero amount
                "USD",
                "Lunch"
        );

        mockMvc.perform(post("/api/v1/expenses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Amount must be greater than zero"));
    }
}
