package com.sandhya.ModernizeX.controller;

import com.sandhya.ModernizeX.config.SecurityConfig;
import com.sandhya.ModernizeX.dto.AnalysisRunResponse;
import com.sandhya.ModernizeX.entity.CompatibilityResult;
import com.sandhya.ModernizeX.enums.AnalysisStatus;
import com.sandhya.ModernizeX.enums.CompatibilityStatus;
import com.sandhya.ModernizeX.exception.GlobalExceptionHandler;
import com.sandhya.ModernizeX.service.AnalysisOrchestrator;
import com.sandhya.ModernizeX.service.CompatibilityValidationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AnalysisController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class AnalysisControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AnalysisOrchestrator analysisOrchestrator;

    @MockitoBean
    private CompatibilityValidationService compatibilityValidationService;

    @Test
    @WithMockUser(roles = "VIEWER")
    void getProjectAnalyses_shouldReturnRunsNewestFirst() throws Exception {
        AnalysisRunResponse newer = new AnalysisRunResponse(
                2L, 1L, AnalysisStatus.COMPLETED, LocalDateTime.now(), LocalDateTime.now(), null, null);
        AnalysisRunResponse older = new AnalysisRunResponse(
                1L, 1L, AnalysisStatus.FAILED, LocalDateTime.now().minusMinutes(5), LocalDateTime.now().minusMinutes(4), "Bad dir", null);

        when(analysisOrchestrator.getAnalysesForProject(1L)).thenReturn(List.of(newer, older));

        mockMvc.perform(get("/api/v1/projects/1/analyses"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].id").value(2L))
                .andExpect(jsonPath("$[0].status").value("COMPLETED"))
                .andExpect(jsonPath("$[1].id").value(1L))
                .andExpect(jsonPath("$[1].status").value("FAILED"))
                .andExpect(jsonPath("$[1].errorMessage").value("Bad dir"));
    }

    @Test
    @WithMockUser(roles = "VIEWER")
    void getCompatibilityResults_shouldReadSavedResultsWithoutRerunning() throws Exception {
        CompatibilityResult saved = CompatibilityResult.builder()
                .id(5L)
                .testCaseId(1L)
                .analysisRunId(10L)
                .passed(false)
                .status(CompatibilityStatus.SKIPPED)
                .legacyStatus(-1)
                .modernStatus(-1)
                .differences("Legacy unreachable")
                .executedAt(LocalDateTime.now())
                .build();

        when(compatibilityValidationService.getCompatibilityResults(10L)).thenReturn(List.of(saved));

        mockMvc.perform(get("/api/v1/analyses/10/compatibility-results"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].status").value("SKIPPED"))
                .andExpect(jsonPath("$[0].passed").value(false));

        verify(compatibilityValidationService).getCompatibilityResults(10L);
        verify(compatibilityValidationService, never()).runCompatibilityTests(10L);
    }

    @Test
    @WithMockUser(roles = "ANALYST")
    void runCompatibilityTests_shouldExecuteTestsOnPost() throws Exception {
        CompatibilityResult result = CompatibilityResult.builder()
                .id(6L)
                .testCaseId(1L)
                .analysisRunId(10L)
                .passed(true)
                .status(CompatibilityStatus.PASSED)
                .legacyStatus(201)
                .modernStatus(201)
                .differences("Matches")
                .executedAt(LocalDateTime.now())
                .build();

        when(compatibilityValidationService.runCompatibilityTests(10L)).thenReturn(List.of(result));

        mockMvc.perform(post("/api/v1/analyses/10/compatibility-tests"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("PASSED"))
                .andExpect(jsonPath("$[0].passed").value(true));

        verify(compatibilityValidationService).runCompatibilityTests(10L);
    }

    @Test
    @WithMockUser(roles = "ANALYST")
    void startAnalysis_withoutJsonContentType_shouldReturn201() throws Exception {
        AnalysisRunResponse run = new AnalysisRunResponse(
                1L, 1L, AnalysisStatus.COMPLETED, LocalDateTime.now(), LocalDateTime.now(), null, null);
        when(analysisOrchestrator.startAnalysisRun(1L, (com.sandhya.ModernizeX.dto.StartAnalysisRequest) null))
                .thenReturn(run);

        mockMvc.perform(post("/api/v1/projects/1/analyses"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("COMPLETED"));
    }
}
