package com.sandhya.ModernizeX.dto;

import com.sandhya.ModernizeX.entity.ApiEndpoint;

public record ApiEndpointResponse(
    Long id,
    Long analysisRunId,
    String path,
    String httpMethod,
    String controllerClass,
    String methodName,
    String requestType,
    String responseType,
    String sourceReference
) {
    public static ApiEndpointResponse fromEntity(ApiEndpoint entity) {
        return new ApiEndpointResponse(
            entity.getId(),
            entity.getAnalysisRunId(),
            entity.getPath(),
            entity.getHttpMethod(),
            entity.getControllerClass(),
            entity.getMethodName(),
            entity.getRequestType(),
            entity.getResponseType(),
            entity.getSourceReference()
        );
    }
}
