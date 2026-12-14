package com.example.powerdetection.dto;

import java.math.BigDecimal;
import java.util.List;

public record DashboardResponse(
        long totalConsumers,
        long totalReadings,
        BigDecimal totalConsumptionKwh,
        long normalReadings,
        long suspiciousReadings,
        long unreviewedAlerts,
        List<TrendPoint> sevenDayTrend) {
    public record TrendPoint(String date, BigDecimal consumptionKwh) {}
}
