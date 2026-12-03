package com.sandhya.ModernizeX.dto;

public record StartAnalysisRequest(
    String sourceLocation,
    String branch,
    String accessToken
) {
    public StartAnalysisRequest(String sourceLocation) {
        this(sourceLocation, null, null);
    }
}
