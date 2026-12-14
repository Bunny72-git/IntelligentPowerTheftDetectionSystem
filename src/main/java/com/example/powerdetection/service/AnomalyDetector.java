package com.example.powerdetection.service;

import com.example.powerdetection.config.DetectionProperties;
import com.example.powerdetection.entity.DetectionStatus;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

public class AnomalyDetector {
    private final DetectionProperties properties;

    public AnomalyDetector(DetectionProperties properties) {
        this.properties = properties;
    }

    public Result analyze(BigDecimal currentKwh, List<BigDecimal> previousReadings) {
        if (previousReadings.isEmpty()) {
            return new Result(DetectionStatus.NORMAL, "No prior readings are available to establish a baseline.",
                    null, null);
        }

        BigDecimal baseline = previousReadings.stream()
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(previousReadings.size()), 3, RoundingMode.HALF_UP);

        if (baseline.compareTo(properties.getMinimumBaselineKwh()) < 0) {
            return new Result(DetectionStatus.NORMAL, "The historical baseline is too small for a reliable comparison.",
                    baseline, null);
        }

        BigDecimal difference = currentKwh.subtract(baseline);
        BigDecimal deviation = difference.abs()
                .multiply(BigDecimal.valueOf(100))
                .divide(baseline, 2, RoundingMode.HALF_UP);
        if (deviation.compareTo(properties.getVariationPercent()) >= 0) {
            String direction = difference.signum() > 0 ? "above" : "below";
            return new Result(
                    DetectionStatus.SUSPICIOUS,
                    "Potentially suspicious consumption is " + deviation.toPlainString() + "% " + direction
                            + " the mean of the previous " + previousReadings.size() + " reading(s).",
                    baseline,
                    deviation);
        }

        return new Result(DetectionStatus.NORMAL,
                "Consumption variation is within the configured ±"
                        + properties.getVariationPercent().stripTrailingZeros().toPlainString() + "% threshold.",
                baseline,
                deviation);
    }

    public record Result(DetectionStatus status, String reason, BigDecimal baselineKwh, BigDecimal deviationPercent) {}
}
