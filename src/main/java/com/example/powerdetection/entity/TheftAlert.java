package com.example.powerdetection.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "theft_alerts", indexes = {
        @Index(name = "idx_alert_reviewed_created", columnList = "reviewed, created_at")
})
public class TheftAlert {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "history_id", nullable = false, unique = true)
    private DetectionHistory history;

    @Column(nullable = false)
    private boolean reviewed;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @PrePersist
    void setCreatedAt() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    public Long getId() { return id; }
    public DetectionHistory getHistory() { return history; }
    public void setHistory(DetectionHistory history) { this.history = history; }
    public boolean isReviewed() { return reviewed; }
    public void setReviewed(boolean reviewed) { this.reviewed = reviewed; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getReviewedAt() { return reviewedAt; }
    public void setReviewedAt(Instant reviewedAt) { this.reviewedAt = reviewedAt; }
}
