package com.sandhya.ModernizeX.dto;

import com.sandhya.ModernizeX.entity.Finding;
import com.sandhya.ModernizeX.enums.FindingCategory;
import com.sandhya.ModernizeX.enums.FindingSeverity;

public record FindingResponse(
    Long id,
    Long analysisRunId,
    FindingCategory category,
    FindingSeverity severity,
    String title,
    String description,
    String recommendation,
    String sourceReference,
    Double confidence,
    Boolean requiresHumanReview
) {
    public static FindingResponse fromEntity(Finding entity) {
        return new FindingResponse(
            entity.getId(),
            entity.getAnalysisRunId(),
            entity.getCategory(),
            entity.getSeverity(),
            entity.getTitle(),
            entity.getDescription(),
            entity.getRecommendation(),
            entity.getSourceReference(),
            entity.getConfidence(),
            entity.getRequiresHumanReview()
        );
    }
}
