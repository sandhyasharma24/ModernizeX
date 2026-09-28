package com.sandhya.ModernizeX.dto;

import com.sandhya.ModernizeX.entity.CompatibilityTestCase;

public record CompatibilityTestCaseResponse(
    Long id,
    Long analysisRunId,
    String name,
    String description,
    String inputJson,
    Integer expectedLegacyStatus,
    Integer expectedModernStatus,
    String expectedOutcome
) {
    public static CompatibilityTestCaseResponse fromEntity(CompatibilityTestCase entity) {
        return new CompatibilityTestCaseResponse(
            entity.getId(),
            entity.getAnalysisRunId(),
            entity.getName(),
            entity.getDescription(),
            entity.getInputJson(),
            entity.getExpectedLegacyStatus(),
            entity.getExpectedModernStatus(),
            entity.getExpectedOutcome()
        );
    }
}
