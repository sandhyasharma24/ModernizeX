package com.sandhya.ModernizeX.dto;

import com.sandhya.ModernizeX.enums.SourceType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateProjectRequest(
    @NotBlank(message = "Name must not be blank")
    @Size(max = 255, message = "Name must not exceed 255 characters")
    String name,

    @Size(max = 2000, message = "Description must not exceed 2000 characters")
    String description,

    @NotNull(message = "Source type must not be null")
    SourceType sourceType,

    @NotBlank(message = "Source location must not be blank")
    @Size(max = 500, message = "Source location must not exceed 500 characters")
    String sourceLocation,

    @Size(max = 255, message = "Source branch must not exceed 255 characters")
    String sourceBranch
) {
    public CreateProjectRequest(String name, String description, SourceType sourceType, String sourceLocation) {
        this(name, description, sourceType, sourceLocation, null);
    }
}
