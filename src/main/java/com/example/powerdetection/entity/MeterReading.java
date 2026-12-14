package com.example.powerdetection.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "meter_readings", indexes = {
        @Index(name = "idx_reading_consumer_recorded", columnList = "consumer_id, recorded_at"),
        @Index(name = "idx_reading_recorded", columnList = "recorded_at")
})
public class MeterReading {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "consumer_id", nullable = false)
    private Consumer consumer;

    @Column(name = "consumption_kwh", nullable = false, precision = 12, scale = 3)
    private BigDecimal consumptionKwh;

    @Column(name = "recorded_at", nullable = false)
    private Instant recordedAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ReadingSource source;

    @PrePersist
    void setRecordedAt() {
        if (recordedAt == null) {
            recordedAt = Instant.now();
        }
    }

    public Long getId() { return id; }
    public Consumer getConsumer() { return consumer; }
    public void setConsumer(Consumer consumer) { this.consumer = consumer; }
    public BigDecimal getConsumptionKwh() { return consumptionKwh; }
    public void setConsumptionKwh(BigDecimal consumptionKwh) { this.consumptionKwh = consumptionKwh; }
    public Instant getRecordedAt() { return recordedAt; }
    public void setRecordedAt(Instant recordedAt) { this.recordedAt = recordedAt; }
    public ReadingSource getSource() { return source; }
    public void setSource(ReadingSource source) { this.source = source; }
}
