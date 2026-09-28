package com.sandhya.ModernizeX.dto;

import java.util.List;

public record AggregateReportResponse(
    ProjectResponse project,
    AnalysisRunResponse analysisRun,
    List<ApiEndpointResponse> extractedEndpoints,
    List<BusinessRuleResponse> businessRules,
    List<FindingResponse> findings,
    List<CompatibilityResultResponse> compatibilityResults,
    ModernizationReportResponse modernizationReport
) {}
