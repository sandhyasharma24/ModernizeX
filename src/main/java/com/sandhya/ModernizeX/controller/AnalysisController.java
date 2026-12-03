package com.sandhya.ModernizeX.controller;

import com.sandhya.ModernizeX.dto.AggregateReportResponse;
import com.sandhya.ModernizeX.dto.AnalysisRunResponse;
import com.sandhya.ModernizeX.dto.ApiEndpointResponse;
import com.sandhya.ModernizeX.dto.BusinessRuleResponse;
import com.sandhya.ModernizeX.dto.CompatibilityResultResponse;
import com.sandhya.ModernizeX.dto.FindingResponse;
import com.sandhya.ModernizeX.dto.StartAnalysisRequest;
import com.sandhya.ModernizeX.entity.CompatibilityResult;
import com.sandhya.ModernizeX.service.AnalysisOrchestrator;
import com.sandhya.ModernizeX.service.CompatibilityValidationService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping
public class AnalysisController {

    private final AnalysisOrchestrator analysisOrchestrator;
    private final CompatibilityValidationService compatibilityValidationService;

    public AnalysisController(AnalysisOrchestrator analysisOrchestrator,
                              CompatibilityValidationService compatibilityValidationService) {
        this.analysisOrchestrator = analysisOrchestrator;
        this.compatibilityValidationService = compatibilityValidationService;
    }

    @PostMapping(value = "/api/v1/projects/{projectId}/analyses", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<AnalysisRunResponse> startAnalysis(
            @PathVariable Long projectId,
            @RequestBody(required = false) StartAnalysisRequest request) {
        AnalysisRunResponse response = analysisOrchestrator.startAnalysisRun(projectId, request);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @PostMapping(value = "/api/v1/projects/{projectId}/analyses", consumes = "!" + MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<AnalysisRunResponse> startAnalysisWithoutBody(@PathVariable Long projectId) {
        AnalysisRunResponse response = analysisOrchestrator.startAnalysisRun(projectId, (StartAnalysisRequest) null);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @GetMapping("/api/v1/projects/{projectId}/analyses")
    public ResponseEntity<List<AnalysisRunResponse>> getProjectAnalyses(@PathVariable Long projectId) {
        return ResponseEntity.ok(analysisOrchestrator.getAnalysesForProject(projectId));
    }

    @GetMapping("/api/v1/analyses/{analysisId}")
    public ResponseEntity<AnalysisRunResponse> getAnalysisRun(@PathVariable Long analysisId) {
        return ResponseEntity.ok(analysisOrchestrator.getAnalysisRun(analysisId));
    }

    @GetMapping("/api/v1/analyses/{analysisId}/endpoints")
    public ResponseEntity<List<ApiEndpointResponse>> getExtractedEndpoints(@PathVariable Long analysisId) {
        return ResponseEntity.ok(analysisOrchestrator.getEndpointsForAnalysis(analysisId));
    }

    @GetMapping("/api/v1/analyses/{analysisId}/business-rules")
    public ResponseEntity<List<BusinessRuleResponse>> getExtractedBusinessRules(@PathVariable Long analysisId) {
        return ResponseEntity.ok(analysisOrchestrator.getBusinessRulesForAnalysis(analysisId));
    }

    @GetMapping("/api/v1/analyses/{analysisId}/findings")
    public ResponseEntity<List<FindingResponse>> getModernizationFindings(@PathVariable Long analysisId) {
        return ResponseEntity.ok(analysisOrchestrator.getFindingsForAnalysis(analysisId));
    }

    @PostMapping("/api/v1/analyses/{analysisId}/compatibility-tests")
    public ResponseEntity<List<CompatibilityResultResponse>> runCompatibilityTests(@PathVariable Long analysisId) {
        List<CompatibilityResult> results = compatibilityValidationService.runCompatibilityTests(analysisId);
        List<CompatibilityResultResponse> dtoList = results.stream()
                .map(CompatibilityResultResponse::fromEntity)
                .toList();
        return ResponseEntity.ok(dtoList);
    }

    @GetMapping("/api/v1/analyses/{analysisId}/compatibility-results")
    public ResponseEntity<List<CompatibilityResultResponse>> getCompatibilityResults(@PathVariable Long analysisId) {
        List<CompatibilityResultResponse> dtoList = compatibilityValidationService.getCompatibilityResults(analysisId).stream()
                .map(CompatibilityResultResponse::fromEntity)
                .toList();
        return ResponseEntity.ok(dtoList);
    }

    @GetMapping("/api/v1/analyses/{analysisId}/report")
    public ResponseEntity<AggregateReportResponse> getAggregateReport(@PathVariable Long analysisId) {
        return ResponseEntity.ok(analysisOrchestrator.getAggregateReport(analysisId));
    }
}
