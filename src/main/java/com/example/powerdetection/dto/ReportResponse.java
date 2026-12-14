package com.example.powerdetection.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record ReportResponse(String period, BigDecimal totalConsumptionKwh, List<ConsumerUsage> consumers,
                             List<SuspiciousReading> suspiciousReadings) {
    public record ConsumerUsage(long consumerId, String consumerName, BigDecimal consumptionKwh,
                                long readingCount) {}
    public record SuspiciousReading(long readingId, long consumerId, String consumerName,
                                    BigDecimal consumptionKwh, BigDecimal baselineKwh,
                                    BigDecimal deviationPercent, String reason, Instant detectedAt) {}
}
