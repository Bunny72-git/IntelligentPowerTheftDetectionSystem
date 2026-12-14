package com.example.powerdetection.dto;

import com.example.powerdetection.entity.ReadingSource;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.Instant;

public record MeterReadingRequest(
        @NotNull @Positive Long consumerId,
        @NotNull @DecimalMin("0.0") @DecimalMax("1000000.0") BigDecimal consumptionKwh,
        Instant recordedAt,
        ReadingSource source) {}
