package com.sandhya.ModernizeX.dto;

import com.sandhya.ModernizeX.entity.CompatibilityResult;

import java.time.LocalDateTime;

public record CompatibilityResultResponse(
    Long id,
    Long testCaseId,
    Long analysisRunId,
    Boolean passed,
    Integer legacyStatus,
    Integer modernStatus,
    String differences,
    LocalDateTime executedAt
) {
    public static CompatibilityResultResponse fromEntity(CompatibilityResult entity) {
        return new CompatibilityResultResponse(
            entity.getId(),
            entity.getTestCaseId(),
            entity.getAnalysisRunId(),
            entity.getPassed(),
            entity.getLegacyStatus(),
            entity.getModernStatus(),
            entity.getDifferences(),
            entity.getExecutedAt()
        );
    }
}
