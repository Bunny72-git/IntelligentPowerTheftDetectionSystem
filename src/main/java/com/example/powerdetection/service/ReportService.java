package com.example.powerdetection.service;

import com.example.powerdetection.dto.ReportResponse;
import com.example.powerdetection.entity.AppUser;
import com.example.powerdetection.entity.DetectionHistory;
import com.example.powerdetection.entity.MeterReading;
import com.example.powerdetection.entity.UserRole;
import com.example.powerdetection.exception.ResourceNotFoundException;
import com.example.powerdetection.repository.DetectionHistoryRepository;
import com.example.powerdetection.repository.MeterReadingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ReportService {
    private final MeterReadingRepository readingRepository;
    private final DetectionHistoryRepository historyRepository;

    public ReportService(MeterReadingRepository readingRepository, DetectionHistoryRepository historyRepository) {
        this.readingRepository = readingRepository;
        this.historyRepository = historyRepository;
    }

    @Transactional(readOnly = true)
    public ReportResponse generate(String period, Instant start, Instant end, AppUser user) {
        boolean administrator = user.getRole() == UserRole.ADMIN;
        List<MeterReading> readings = administrator
                ? readingRepository.findByRecordedAtGreaterThanEqualAndRecordedAtLessThanOrderByRecordedAtAsc(
                        start, end)
                : readingRepository
                        .findByConsumer_OwnerUser_IdAndRecordedAtGreaterThanEqualAndRecordedAtLessThanOrderByRecordedAtAsc(
                                user.getId(), start, end);
        Map<Long, UsageAccumulator> totals = new LinkedHashMap<>();
        BigDecimal grandTotal = BigDecimal.ZERO;
        for (MeterReading reading : readings) {
            long consumerId = reading.getConsumer().getId();
            UsageAccumulator accumulator = totals.computeIfAbsent(
                    consumerId, ignored -> new UsageAccumulator(consumerId, reading.getConsumer().getName()));
            accumulator.add(reading.getConsumptionKwh());
            grandTotal = grandTotal.add(reading.getConsumptionKwh());
        }

        List<DetectionHistory> history = administrator
                ? historyRepository
                        .findByReading_RecordedAtGreaterThanEqualAndReading_RecordedAtLessThanOrderByReading_RecordedAtDesc(
                                start, end)
                : historyRepository
                        .findByReading_Consumer_OwnerUser_IdAndReading_RecordedAtGreaterThanEqualAndReading_RecordedAtLessThanOrderByReading_RecordedAtDesc(
                                user.getId(), start, end);
        List<ReportResponse.SuspiciousReading> suspicious = history.stream()
                .filter(item -> item.getStatus() == com.example.powerdetection.entity.DetectionStatus.SUSPICIOUS)
                .map(item -> suspiciousReading(item, administrator, user.getId()))
                .toList();

        return new ReportResponse(
                period,
                grandTotal,
                totals.values().stream().map(UsageAccumulator::toResponse).toList(),
                suspicious);
    }

    private ReportResponse.SuspiciousReading suspiciousReading(
            DetectionHistory history, boolean administrator, long ownerId) {
        MeterReading reading = history.getReading();
        if (!administrator
                && (reading.getConsumer().getOwnerUser() == null
                || !reading.getConsumer().getOwnerUser().getId().equals(ownerId))) {
            throw new ResourceNotFoundException("The requested suspicious reading was not found.");
        }
        return new ReportResponse.SuspiciousReading(
                reading.getId(),
                reading.getConsumer().getId(),
                reading.getConsumer().getName(),
                reading.getConsumptionKwh(),
                history.getBaselineKwh(),
                history.getDeviationPercent(),
                history.getReason(),
                history.getDetectedAt());
    }

    private static class UsageAccumulator {
        private final long consumerId;
        private final String consumerName;
        private BigDecimal total = BigDecimal.ZERO;
        private long readingCount;

        private UsageAccumulator(long consumerId, String consumerName) {
            this.consumerId = consumerId;
            this.consumerName = consumerName;
        }

        private void add(BigDecimal value) {
            total = total.add(value);
            readingCount++;
        }

        private ReportResponse.ConsumerUsage toResponse() {
            return new ReportResponse.ConsumerUsage(consumerId, consumerName, total, readingCount);
        }
    }
}
