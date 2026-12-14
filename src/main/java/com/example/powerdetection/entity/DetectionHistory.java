package com.example.powerdetection.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "detection_history", indexes = {
        @Index(name = "idx_detection_detected_at", columnList = "detected_at")
})
public class DetectionHistory {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reading_id", nullable = false, unique = true)
    private MeterReading reading;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DetectionStatus status;

    @Column(nullable = false, length = 500)
    private String reason;

    @Column(name = "baseline_kwh", precision = 12, scale = 3)
    private BigDecimal baselineKwh;

    @Column(name = "deviation_percent", precision = 9, scale = 2)
    private BigDecimal deviationPercent;

    @Column(name = "detected_at", nullable = false, updatable = false)
    private Instant detectedAt;

    @PrePersist
    void setDetectedAt() {
        if (detectedAt == null) {
            detectedAt = Instant.now();
        }
    }

    public Long getId() { return id; }
    public MeterReading getReading() { return reading; }
    public void setReading(MeterReading reading) { this.reading = reading; }
    public DetectionStatus getStatus() { return status; }
    public void setStatus(DetectionStatus status) { this.status = status; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public BigDecimal getBaselineKwh() { return baselineKwh; }
    public void setBaselineKwh(BigDecimal baselineKwh) { this.baselineKwh = baselineKwh; }
    public BigDecimal getDeviationPercent() { return deviationPercent; }
    public void setDeviationPercent(BigDecimal deviationPercent) { this.deviationPercent = deviationPercent; }
    public Instant getDetectedAt() { return detectedAt; }
}
