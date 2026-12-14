package com.example.powerdetection.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record SimulateReadingsRequest(
        @NotNull @Positive Long consumerId,
        @Min(1) @Max(100) int count,
        boolean includeAnomaly) {}
