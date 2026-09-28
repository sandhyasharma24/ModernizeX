package com.sandhya.ModernizeX.dto;

import com.sandhya.ModernizeX.entity.SourceFile;

public record SourceFileResponse(
    Long id,
    Long analysisRunId,
    String relativePath,
    String fileName,
    String language,
    Long sizeBytes,
    String sourceReference
) {
    public static SourceFileResponse fromEntity(SourceFile entity) {
        return new SourceFileResponse(
            entity.getId(),
            entity.getAnalysisRunId(),
            entity.getRelativePath(),
            entity.getFileName(),
            entity.getLanguage(),
            entity.getSizeBytes(),
            entity.getSourceReference()
        );
    }
}
