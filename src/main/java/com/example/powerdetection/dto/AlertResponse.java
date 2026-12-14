package com.example.powerdetection.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record AlertResponse(
        long id,
        long consumerId,
        String consumerName,
        String meterNumber,
        long readingId,
        BigDecimal consumptionKwh,
        BigDecimal baselineKwh,
        BigDecimal deviationPercent,
        String reason,
        Instant createdAt,
        boolean reviewed,
        Instant reviewedAt) {}
