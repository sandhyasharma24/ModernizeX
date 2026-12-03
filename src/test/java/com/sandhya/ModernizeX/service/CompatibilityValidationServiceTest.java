package com.sandhya.ModernizeX.service;

import com.sandhya.ModernizeX.entity.CompatibilityResult;
import com.sandhya.ModernizeX.entity.CompatibilityTestCase;
import com.sandhya.ModernizeX.enums.CompatibilityStatus;
import com.sandhya.ModernizeX.repository.AnalysisRunRepository;
import com.sandhya.ModernizeX.repository.CompatibilityResultRepository;
import com.sandhya.ModernizeX.repository.CompatibilityTestCaseRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CompatibilityValidationServiceTest {

    @Mock
    private CompatibilityTestCaseRepository testCaseRepository;

    @Mock
    private CompatibilityResultRepository resultRepository;

    @Mock
    private AnalysisRunRepository analysisRunRepository;

    @Mock
    private RestTemplate restTemplate;

    private CompatibilityValidationService service;

    private CompatibilityTestCase sampleTestCase;

    @BeforeEach
    void setUp() {
        service = new CompatibilityValidationService(
                testCaseRepository,
                resultRepository,
                analysisRunRepository,
                restTemplate,
                "http://localhost:8081/legacy/expenses",
                "http://localhost:8080/api/v1/expenses",
                "analyst_dev_pass"
        );

        sampleTestCase = CompatibilityTestCase.builder()
                .id(10L)
                .analysisRunId(1L)
                .name("TC-1: Valid Expense")
                .description("Test valid expense")
                .inputJson("{\"amt\":100}")
                .expectedLegacyStatus(201)
                .expectedModernStatus(201)
                .expectedOutcome("201 from both")
                .build();
    }

    @Test
    void runCompatibilityTests_whenTargetServiceUnreachable_shouldMarkSkippedAndNotPassed() {
        when(analysisRunRepository.existsById(1L)).thenReturn(true);
        when(testCaseRepository.findByAnalysisRunId(1L)).thenReturn(List.of(sampleTestCase));
        when(resultRepository.save(any(CompatibilityResult.class))).thenAnswer(inv -> inv.getArgument(0));
        when(restTemplate.exchange(eq("http://localhost:8081/legacy/expenses"), eq(HttpMethod.POST), any(HttpEntity.class), eq(String.class)))
                .thenThrow(new ResourceAccessException("Connection refused"));
        when(restTemplate.exchange(eq("http://localhost:8080/api/v1/expenses"), eq(HttpMethod.POST), any(HttpEntity.class), eq(String.class)))
                .thenReturn(ResponseEntity.status(HttpStatus.CREATED).body("{}"));

        List<CompatibilityResult> results = service.runCompatibilityTests(1L);

        assertThat(results).hasSize(1);
        CompatibilityResult res = results.get(0);
        assertThat(res.getStatus()).isEqualTo(CompatibilityStatus.SKIPPED);
        assertThat(res.getPassed()).isFalse();
        assertThat(res.getLegacyStatus()).isEqualTo(-1);
        assertThat(res.getModernStatus()).isEqualTo(201);
        assertThat(res.getDifferences()).contains("Legacy API unreachable");
        verify(resultRepository).deleteByAnalysisRunId(1L);
    }

    @Test
    void runCompatibilityTests_whenBothMatchExpected_shouldMarkPassed() {
        when(analysisRunRepository.existsById(1L)).thenReturn(true);
        when(testCaseRepository.findByAnalysisRunId(1L)).thenReturn(List.of(sampleTestCase));
        when(resultRepository.save(any(CompatibilityResult.class))).thenAnswer(inv -> inv.getArgument(0));
        when(restTemplate.exchange(eq("http://localhost:8081/legacy/expenses"), eq(HttpMethod.POST), any(HttpEntity.class), eq(String.class)))
                .thenReturn(ResponseEntity.status(HttpStatus.CREATED).body("{}"));
        when(restTemplate.exchange(eq("http://localhost:8080/api/v1/expenses"), eq(HttpMethod.POST), any(HttpEntity.class), eq(String.class)))
                .thenReturn(ResponseEntity.status(HttpStatus.CREATED).body("{}"));

        List<CompatibilityResult> results = service.runCompatibilityTests(1L);

        assertThat(results).hasSize(1);
        assertThat(results.get(0).getStatus()).isEqualTo(CompatibilityStatus.PASSED);
        assertThat(results.get(0).getPassed()).isTrue();
    }

    @Test
    void runCompatibilityTests_whenStatusMismatches_shouldMarkFailed() {
        when(analysisRunRepository.existsById(1L)).thenReturn(true);
        when(testCaseRepository.findByAnalysisRunId(1L)).thenReturn(List.of(sampleTestCase));
        when(resultRepository.save(any(CompatibilityResult.class))).thenAnswer(inv -> inv.getArgument(0));
        when(restTemplate.exchange(eq("http://localhost:8081/legacy/expenses"), eq(HttpMethod.POST), any(HttpEntity.class), eq(String.class)))
                .thenReturn(ResponseEntity.ok("{}"));
        when(restTemplate.exchange(eq("http://localhost:8080/api/v1/expenses"), eq(HttpMethod.POST), any(HttpEntity.class), eq(String.class)))
                .thenReturn(ResponseEntity.status(HttpStatus.CREATED).body("{}"));

        List<CompatibilityResult> results = service.runCompatibilityTests(1L);

        assertThat(results).hasSize(1);
        assertThat(results.get(0).getStatus()).isEqualTo(CompatibilityStatus.FAILED);
        assertThat(results.get(0).getPassed()).isFalse();
    }

    @Test
    void getCompatibilityResults_shouldReturnSavedResultsWithoutExecutingHttpRequests() {
        CompatibilityResult saved = CompatibilityResult.builder()
                .id(1L)
                .analysisRunId(1L)
                .testCaseId(10L)
                .passed(false)
                .status(CompatibilityStatus.SKIPPED)
                .legacyStatus(-1)
                .modernStatus(-1)
                .differences("Skipped")
                .build();
        when(analysisRunRepository.existsById(1L)).thenReturn(true);
        when(resultRepository.findByAnalysisRunId(1L)).thenReturn(List.of(saved));

        List<CompatibilityResult> results = service.getCompatibilityResults(1L);

        assertThat(results).containsExactly(saved);
        verifyNoInteractions(restTemplate);
    }
}
