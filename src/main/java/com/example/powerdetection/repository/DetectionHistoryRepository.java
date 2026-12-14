package com.example.powerdetection.repository;

import com.example.powerdetection.entity.DetectionHistory;
import com.example.powerdetection.entity.DetectionStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface DetectionHistoryRepository extends JpaRepository<DetectionHistory, Long> {
    long countByStatus(DetectionStatus status);
    long countByReading_Consumer_OwnerUser_IdAndStatus(long ownerId, DetectionStatus status);
    List<DetectionHistory> findByReading_RecordedAtGreaterThanEqualAndReading_RecordedAtLessThanOrderByReading_RecordedAtDesc(
            Instant start, Instant end);
    List<DetectionHistory> findByReading_Consumer_OwnerUser_IdAndReading_RecordedAtGreaterThanEqualAndReading_RecordedAtLessThanOrderByReading_RecordedAtDesc(
            long ownerId, Instant start, Instant end);
    Optional<DetectionHistory> findByReading_Id(long readingId);
}
