package com.example.powerdetection.service;

import com.example.powerdetection.config.DetectionProperties;
import com.example.powerdetection.entity.DetectionStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class AnomalyDetectorTest {
    private AnomalyDetector detector;

    @BeforeEach
    void setUp() {
        detector = new AnomalyDetector(new DetectionProperties());
    }

    @Test
    void treatsOrdinaryConsumptionVariationAsNormal() {
        AnomalyDetector.Result result = detector.analyze(new BigDecimal("15"), List.of(new BigDecimal("10")));

        assertThat(result.status()).isEqualTo(DetectionStatus.NORMAL);
        assertThat(result.deviationPercent()).isEqualByComparingTo("50.00");
    }

    @Test
    void flagsHighAndLowChangesAtTheConfiguredThreshold() {
        AnomalyDetector.Result high = detector.analyze(new BigDecimal("18"), List.of(new BigDecimal("10")));
        AnomalyDetector.Result low = detector.analyze(new BigDecimal("2"), List.of(new BigDecimal("10")));

        assertThat(high.status()).isEqualTo(DetectionStatus.SUSPICIOUS);
        assertThat(high.reason()).contains("above");
        assertThat(low.status()).isEqualTo(DetectionStatus.SUSPICIOUS);
        assertThat(low.reason()).contains("below");
    }

    @Test
    void doesNotFlagWhenHistoricalBaselineIsMissingOrTooSmall() {
        AnomalyDetector.Result missing = detector.analyze(new BigDecimal("20"), List.of());
        AnomalyDetector.Result tooSmall =
                detector.analyze(new BigDecimal("20"), List.of(new BigDecimal("0.4"), new BigDecimal("0.6")));

        assertThat(missing.status()).isEqualTo(DetectionStatus.NORMAL);
        assertThat(missing.baselineKwh()).isNull();
        assertThat(tooSmall.status()).isEqualTo(DetectionStatus.NORMAL);
        assertThat(tooSmall.baselineKwh()).isEqualByComparingTo("0.500");
        assertThat(tooSmall.deviationPercent()).isNull();
    }
}
