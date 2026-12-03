package com.sandhya.ModernizeX.security;

import com.sandhya.ModernizeX.config.SecurityConfig;
import com.sandhya.ModernizeX.controller.ModernExpenseController;
import com.sandhya.ModernizeX.controller.ProjectController;
import com.sandhya.ModernizeX.dto.ModernExpenseResponse;
import com.sandhya.ModernizeX.enums.ExpenseCategory;
import com.sandhya.ModernizeX.enums.ExpenseStatus;
import com.sandhya.ModernizeX.exception.GlobalExceptionHandler;
import com.sandhya.ModernizeX.service.ModernExpenseService;
import com.sandhya.ModernizeX.service.ProjectService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({ProjectController.class, ModernExpenseController.class})
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class SecurityRoleTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProjectService projectService;

    @MockitoBean
    private ModernExpenseService modernExpenseService;

    @Test
    @WithMockUser(roles = "VIEWER")
    void viewerRole_canGetProjects_butCannotDeleteProject() throws Exception {
        mockMvc.perform(get("/api/v1/projects"))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/v1/projects/1"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminRole_canDeleteProject() throws Exception {
        mockMvc.perform(delete("/api/v1/projects/1"))
                .andExpect(status().isNoContent());
    }

    @Test
    void unauthenticated_cannotAccessExpensesReadOrWrite() throws Exception {
        mockMvc.perform(get("/api/v1/expenses"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/v1/expenses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"employeeId\":\"EMP-1\",\"category\":\"TRAVEL\",\"amount\":10.00}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "VIEWER")
    void viewerRole_canGetExpenses_butCannotWriteExpenses() throws Exception {
        mockMvc.perform(get("/api/v1/expenses"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/expenses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"employeeId\":\"EMP-1\",\"category\":\"TRAVEL\",\"amount\":10.00}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ANALYST")
    void analystRole_canCreateExpenses() throws Exception {
        when(modernExpenseService.createExpense(any())).thenReturn(new ModernExpenseResponse(
                1L, "EMP-1", ExpenseCategory.TRAVEL, BigDecimal.TEN, "USD", null,
                ExpenseStatus.SUBMITTED, LocalDateTime.now(), null
        ));

        mockMvc.perform(post("/api/v1/expenses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"employeeId\":\"EMP-1\",\"category\":\"TRAVEL\",\"amount\":10.00}"))
                .andExpect(status().isCreated());
    }
}
