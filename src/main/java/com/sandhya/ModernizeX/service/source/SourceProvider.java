package com.sandhya.ModernizeX.service.source;

public interface SourceProvider {

    boolean supports(String sourceLocation);

    ResolvedSource resolve(SourceRequest request);
}
