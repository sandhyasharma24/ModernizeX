package com.sandhya.ModernizeX.dto;

import com.sandhya.ModernizeX.entity.ModernizationReport;

import java.time.LocalDateTime;

public record ModernizationReportResponse(
    Long id,
    Long analysisRunId,
    String executiveSummary,
    String currentState,
    String targetState,
    String identifiedRisks,
    String migrationPhases,
    String compatibilityRequirements,
    String testingRequirements,
    String humanReviewItems,
    LocalDateTime createdAt
) {
    public static ModernizationReportResponse fromEntity(ModernizationReport entity) {
        return new ModernizationReportResponse(
            entity.getId(),
            entity.getAnalysisRunId(),
            entity.getExecutiveSummary(),
            entity.getCurrentState(),
            entity.getTargetState(),
            entity.getIdentifiedRisks(),
            entity.getMigrationPhases(),
            entity.getCompatibilityRequirements(),
            entity.getTestingRequirements(),
            entity.getHumanReviewItems(),
            entity.getCreatedAt()
        );
    }
}
