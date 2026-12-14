package com.example.powerdetection.dto;

import com.example.powerdetection.entity.DetectionStatus;
import com.example.powerdetection.entity.ReadingSource;

import java.math.BigDecimal;
import java.time.Instant;

public record MeterReadingResponse(
        long id,
        long consumerId,
        String consumerName,
        String meterNumber,
        BigDecimal consumptionKwh,
        Instant recordedAt,
        ReadingSource source,
        DetectionStatus detectionStatus,
        String detectionReason,
        BigDecimal baselineKwh,
        BigDecimal deviationPercent) {}
