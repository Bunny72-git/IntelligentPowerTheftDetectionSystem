package com.example.powerdetection.dto;

import com.example.powerdetection.entity.DetectionStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record DetectionHistoryResponse(
        long readingId, long consumerId, String consumerName, BigDecimal consumptionKwh,
        DetectionStatus status, String reason, BigDecimal baselineKwh, BigDecimal deviationPercent,
        Instant detectedAt) {}
