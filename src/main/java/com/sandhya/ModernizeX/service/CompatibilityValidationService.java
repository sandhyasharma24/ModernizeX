package com.sandhya.ModernizeX.service;

import com.sandhya.ModernizeX.entity.CompatibilityResult;
import com.sandhya.ModernizeX.entity.CompatibilityTestCase;
import com.sandhya.ModernizeX.enums.CompatibilityStatus;
import com.sandhya.ModernizeX.exception.ResourceNotFoundException;
import com.sandhya.ModernizeX.repository.AnalysisRunRepository;
import com.sandhya.ModernizeX.repository.CompatibilityResultRepository;
import com.sandhya.ModernizeX.repository.CompatibilityTestCaseRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestTemplate;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

@Service
public class CompatibilityValidationService {

    private final CompatibilityTestCaseRepository testCaseRepository;
    private final CompatibilityResultRepository resultRepository;
    private final AnalysisRunRepository analysisRunRepository;
    private final RestTemplate restTemplate;

    private final String legacyBaseUrl;
    private final String modernBaseUrl;
    private final String modernBasicAuthHeader;

    @Autowired
    public CompatibilityValidationService(
            CompatibilityTestCaseRepository testCaseRepository,
            CompatibilityResultRepository resultRepository,
            AnalysisRunRepository analysisRunRepository,
            @Value("${app.compatibility.legacy-url:http://localhost:8081/legacy/expenses}") String legacyBaseUrl,
            @Value("${app.compatibility.modern-url:http://localhost:8080/api/v1/expenses}") String modernBaseUrl,
            @Value("${APP_ANALYST_PASSWORD:${app.security.analyst-password:analyst_dev_pass}}") String analystPassword) {
        this(
                testCaseRepository,
                resultRepository,
                analysisRunRepository,
                createDefaultRestTemplate(),
                legacyBaseUrl,
                modernBaseUrl,
                analystPassword
        );
    }

    CompatibilityValidationService(
            CompatibilityTestCaseRepository testCaseRepository,
            CompatibilityResultRepository resultRepository,
            AnalysisRunRepository analysisRunRepository,
            RestTemplate restTemplate,
            String legacyBaseUrl,
            String modernBaseUrl,
            String analystPassword) {
        this.testCaseRepository = testCaseRepository;
        this.resultRepository = resultRepository;
        this.analysisRunRepository = analysisRunRepository;
        this.restTemplate = restTemplate;
        this.legacyBaseUrl = legacyBaseUrl;
        this.modernBaseUrl = modernBaseUrl;
        String token = Base64.getEncoder()
                .encodeToString(("analyst:" + (analystPassword != null ? analystPassword : "")).getBytes(StandardCharsets.UTF_8));
        this.modernBasicAuthHeader = "Basic " + token;
    }

    private static RestTemplate createDefaultRestTemplate() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(2000);
        factory.setReadTimeout(2000);
        return new RestTemplate(factory);
    }

    @Transactional(readOnly = true)
    public List<CompatibilityResult> getCompatibilityResults(Long analysisRunId) {
        if (!analysisRunRepository.existsById(analysisRunId)) {
            throw new ResourceNotFoundException("Analysis run not found with id: " + analysisRunId);
        }
        return resultRepository.findByAnalysisRunId(analysisRunId);
    }

    @Transactional
    public List<CompatibilityResult> runCompatibilityTests(Long analysisRunId) {
        if (!analysisRunRepository.existsById(analysisRunId)) {
            throw new ResourceNotFoundException("Analysis run not found with id: " + analysisRunId);
        }

        List<CompatibilityTestCase> testCases = testCaseRepository.findByAnalysisRunId(analysisRunId);
        if (testCases.isEmpty()) {
            testCases = initializeDefaultTestCases(analysisRunId);
        }

        // Replace previous results for this run so re-running does not leave stale duplicates
        resultRepository.deleteByAnalysisRunId(analysisRunId);

        List<CompatibilityResult> results = new ArrayList<>();
        for (CompatibilityTestCase tc : testCases) {
            CompatibilityResult res = executeTestCase(analysisRunId, tc);
            results.add(resultRepository.save(res));
        }

        return results;
    }

    private List<CompatibilityTestCase> initializeDefaultTestCases(Long analysisRunId) {
        List<CompatibilityTestCase> list = List.of(
                CompatibilityTestCase.builder()
                        .analysisRunId(analysisRunId)
                        .name("TC-1: Valid Expense Creation")
                        .description("Verify that both legacy and modern APIs accept valid expense creation requests.")
                        .inputJson("{\"employeeId\": \"EMP-101\", \"emp_id\": \"EMP-101\", \"category\": \"TRAVEL\", \"cat\": \"TRAVEL\", \"amount\": 250.00, \"amt\": 250.00, \"currency\": \"USD\"}")
                        .expectedLegacyStatus(201)
                        .expectedModernStatus(201)
                        .expectedOutcome("Both APIs accept valid submission and return 201 Created status.")
                        .build(),

                CompatibilityTestCase.builder()
                        .analysisRunId(analysisRunId)
                        .name("TC-2: Non-Positive Amount Validation")
                        .description("Verify that both legacy and modern APIs reject zero or negative expense amounts.")
                        .inputJson("{\"employeeId\": \"EMP-101\", \"emp_id\": \"EMP-101\", \"category\": \"MEALS\", \"cat\": \"MEALS\", \"amount\": 0.00, \"amt\": 0.00, \"currency\": \"USD\"}")
                        .expectedLegacyStatus(400)
                        .expectedModernStatus(400)
                        .expectedOutcome("Both APIs reject non-positive amounts with HTTP 400 Bad Request.")
                        .build(),

                CompatibilityTestCase.builder()
                        .analysisRunId(analysisRunId)
                        .name("TC-3: High-Value Approval Threshold Submission")
                        .description("Verify submission behavior for high-value expenses exceeding $1000.00 threshold.")
                        .inputJson("{\"employeeId\": \"EMP-102\", \"emp_id\": \"EMP-102\", \"category\": \"EQUIPMENT\", \"cat\": \"EQUIPMENT\", \"amount\": 1500.00, \"amt\": 1500.00, \"currency\": \"USD\"}")
                        .expectedLegacyStatus(201)
                        .expectedModernStatus(201)
                        .expectedOutcome("Both APIs store high-value expenses with SUBMITTED status.")
                        .build()
        );

        List<CompatibilityTestCase> saved = new ArrayList<>();
        for (CompatibilityTestCase tc : list) {
            saved.add(testCaseRepository.save(tc));
        }
        return saved;
    }

    private CompatibilityResult executeTestCase(Long analysisRunId, CompatibilityTestCase tc) {
        HttpHeaders legacyHeaders = new HttpHeaders();
        legacyHeaders.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<String> legacyRequest = new HttpEntity<>(tc.getInputJson(), legacyHeaders);

        HttpHeaders modernHeaders = new HttpHeaders();
        modernHeaders.setContentType(MediaType.APPLICATION_JSON);
        modernHeaders.set(HttpHeaders.AUTHORIZATION, modernBasicAuthHeader);
        HttpEntity<String> modernRequest = new HttpEntity<>(tc.getInputJson(), modernHeaders);

        int legacyStatus = -1;
        int modernStatus = -1;
        boolean legacyReachable = true;
        boolean modernReachable = true;
        StringBuilder diffs = new StringBuilder();

        // 1. Live call to Legacy API (port 8081 by default)
        try {
            ResponseEntity<String> legacyResp = restTemplate.exchange(legacyBaseUrl, HttpMethod.POST, legacyRequest, String.class);
            legacyStatus = legacyResp.getStatusCode().value();
        } catch (HttpStatusCodeException e) {
            legacyStatus = e.getStatusCode().value();
        } catch (Exception e) {
            legacyReachable = false;
            diffs.append("[Legacy API unreachable at ").append(legacyBaseUrl).append(": ").append(e.getMessage()).append("] ");
        }

        // 2. Live call to Modern API (port 8080 by default)
        try {
            ResponseEntity<String> modernResp = restTemplate.exchange(modernBaseUrl, HttpMethod.POST, modernRequest, String.class);
            modernStatus = modernResp.getStatusCode().value();
        } catch (HttpStatusCodeException e) {
            modernStatus = e.getStatusCode().value();
        } catch (Exception e) {
            modernReachable = false;
            diffs.append("[Modern API unreachable at ").append(modernBaseUrl).append(": ").append(e.getMessage()).append("] ");
        }

        CompatibilityStatus status;
        boolean passed;
        if (!legacyReachable || !modernReachable) {
            status = CompatibilityStatus.SKIPPED;
            passed = false;
            diffs.append("Compatibility check skipped because one or both target services could not be reached.");
        } else if (legacyStatus == tc.getExpectedLegacyStatus() && modernStatus == tc.getExpectedModernStatus()) {
            status = CompatibilityStatus.PASSED;
            passed = true;
            diffs.append("Legacy HTTP ").append(legacyStatus)
                    .append(" vs Modern HTTP ").append(modernStatus)
                    .append(" — Semantic behavior matches expected contract.");
        } else {
            status = CompatibilityStatus.FAILED;
            passed = false;
            diffs.append("Legacy HTTP ").append(legacyStatus)
                    .append(" (expected ").append(tc.getExpectedLegacyStatus()).append(")")
                    .append(" vs Modern HTTP ").append(modernStatus)
                    .append(" (expected ").append(tc.getExpectedModernStatus()).append(")")
                    .append(" — Status mismatch detected.");
        }

        return CompatibilityResult.builder()
                .testCaseId(tc.getId())
                .analysisRunId(analysisRunId)
                .passed(passed)
                .status(status)
                .legacyStatus(legacyStatus)
                .modernStatus(modernStatus)
                .differences(diffs.toString())
                .executedAt(LocalDateTime.now())
                .build();
    }
}
