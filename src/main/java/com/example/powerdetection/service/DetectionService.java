package com.example.powerdetection.service;

import com.example.powerdetection.config.DetectionProperties;
import com.example.powerdetection.dto.DetectionHistoryResponse;
import com.example.powerdetection.entity.DetectionHistory;
import com.example.powerdetection.entity.DetectionStatus;
import com.example.powerdetection.entity.MeterReading;
import com.example.powerdetection.entity.TheftAlert;
import com.example.powerdetection.repository.DetectionHistoryRepository;
import com.example.powerdetection.repository.MeterReadingRepository;
import com.example.powerdetection.repository.TheftAlertRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class DetectionService {
    private final AnomalyDetector anomalyDetector;
    private final MeterReadingRepository readingRepository;
    private final DetectionHistoryRepository historyRepository;
    private final TheftAlertRepository alertRepository;

    public DetectionService(DetectionProperties properties,
                            MeterReadingRepository readingRepository,
                            DetectionHistoryRepository historyRepository,
                            TheftAlertRepository alertRepository) {
        this.anomalyDetector = new AnomalyDetector(properties);
        this.readingRepository = readingRepository;
        this.historyRepository = historyRepository;
        this.alertRepository = alertRepository;
    }

    @Transactional
    public DetectionHistoryResponse analyze(MeterReading reading) {
        List<BigDecimal> previousReadings = readingRepository
                .findTop5ByConsumer_IdOrderByRecordedAtDesc(reading.getConsumer().getId()).stream()
                .map(MeterReading::getConsumptionKwh)
                .toList();
        AnomalyDetector.Result result = anomalyDetector.analyze(reading.getConsumptionKwh(), previousReadings);

        DetectionHistory history = new DetectionHistory();
        history.setReading(reading);
        history.setStatus(result.status());
        history.setReason(result.reason());
        history.setBaselineKwh(result.baselineKwh());
        history.setDeviationPercent(result.deviationPercent());
        history = historyRepository.save(history);

        if (result.status() == DetectionStatus.SUSPICIOUS) {
            TheftAlert alert = new TheftAlert();
            alert.setHistory(history);
            alert.setReviewed(false);
            alertRepository.save(alert);
        }
        return toResponse(history);
    }

    @Transactional(readOnly = true)
    public List<DetectionHistoryResponse> findAll() {
        return historyRepository.findAll(Sort.by(Sort.Direction.DESC, "detectedAt")).stream()
                .map(this::toResponse).toList();
    }

    private DetectionHistoryResponse toResponse(DetectionHistory history) {
        MeterReading reading = history.getReading();
        return new DetectionHistoryResponse(
                reading.getId(),
                reading.getConsumer().getId(),
                reading.getConsumer().getName(),
                reading.getConsumptionKwh(),
                history.getStatus(),
                history.getReason(),
                history.getBaselineKwh(),
                history.getDeviationPercent(),
                history.getDetectedAt());
    }
}
