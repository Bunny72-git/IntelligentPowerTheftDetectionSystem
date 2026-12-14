package com.example.powerdetection.service;

import com.example.powerdetection.dto.DashboardResponse;
import com.example.powerdetection.entity.AppUser;
import com.example.powerdetection.entity.DetectionStatus;
import com.example.powerdetection.entity.MeterReading;
import com.example.powerdetection.entity.UserRole;
import com.example.powerdetection.repository.ConsumerRepository;
import com.example.powerdetection.repository.DetectionHistoryRepository;
import com.example.powerdetection.repository.MeterReadingRepository;
import com.example.powerdetection.repository.TheftAlertRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Service
public class DashboardService {
    private final ConsumerRepository consumerRepository;
    private final MeterReadingRepository readingRepository;
    private final DetectionHistoryRepository historyRepository;
    private final TheftAlertRepository alertRepository;

    public DashboardService(ConsumerRepository consumerRepository,
                            MeterReadingRepository readingRepository,
                            DetectionHistoryRepository historyRepository,
                            TheftAlertRepository alertRepository) {
        this.consumerRepository = consumerRepository;
        this.readingRepository = readingRepository;
        this.historyRepository = historyRepository;
        this.alertRepository = alertRepository;
    }

    @Transactional(readOnly = true)
    public DashboardResponse getSummary(AppUser user) {
        boolean administrator = user.getRole() == UserRole.ADMIN;
        List<MeterReading> sevenDayReadings = readingsFromLastSevenDays(user, administrator);
        Map<LocalDate, BigDecimal> totalsByDate = new TreeMap<>();
        for (int day = 6; day >= 0; day--) {
            totalsByDate.put(LocalDate.now(ZoneOffset.UTC).minusDays(day), BigDecimal.ZERO);
        }
        for (MeterReading reading : sevenDayReadings) {
            LocalDate date = reading.getRecordedAt().atZone(ZoneOffset.UTC).toLocalDate();
            totalsByDate.merge(date, reading.getConsumptionKwh(), BigDecimal::add);
        }
        List<DashboardResponse.TrendPoint> trend = new ArrayList<>();
        totalsByDate.forEach((date, total) ->
                trend.add(new DashboardResponse.TrendPoint(date.toString(), total)));

        long totalReadings = administrator
                ? readingRepository.count()
                : readingRepository.countByConsumer_OwnerUser_Id(user.getId());
        long suspiciousReadings = administrator
                ? historyRepository.countByStatus(DetectionStatus.SUSPICIOUS)
                : historyRepository.countByReading_Consumer_OwnerUser_IdAndStatus(
                        user.getId(), DetectionStatus.SUSPICIOUS);
        long unreviewedAlerts = administrator
                ? alertRepository.countByReviewedFalse()
                : alertRepository.countByReviewedFalseAndHistory_Reading_Consumer_OwnerUser_Id(user.getId());

        return new DashboardResponse(
                administrator ? consumerRepository.count() : consumerRepository.countByOwnerUser_Id(user.getId()),
                totalReadings,
                administrator
                        ? readingRepository.sumConsumptionKwh()
                        : readingRepository.sumConsumptionKwhByOwner(user.getId()),
                totalReadings - suspiciousReadings,
                suspiciousReadings,
                unreviewedAlerts,
                trend);
    }

    private List<MeterReading> readingsFromLastSevenDays(AppUser user, boolean administrator) {
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        var start = today.minusDays(6).atStartOfDay(ZoneOffset.UTC).toInstant();
        var end = today.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();
        return administrator
                ? readingRepository.findByRecordedAtGreaterThanEqualAndRecordedAtLessThanOrderByRecordedAtAsc(start, end)
                : readingRepository
                        .findByConsumer_OwnerUser_IdAndRecordedAtGreaterThanEqualAndRecordedAtLessThanOrderByRecordedAtAsc(
                                user.getId(), start, end);
    }
}
