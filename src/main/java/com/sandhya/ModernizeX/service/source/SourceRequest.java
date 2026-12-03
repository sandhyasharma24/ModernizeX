package com.sandhya.ModernizeX.service.source;

public record SourceRequest(
        Long projectId,
        Long analysisRunId,
        String sourceLocation,
        String branch,
        String accessToken
) {}
