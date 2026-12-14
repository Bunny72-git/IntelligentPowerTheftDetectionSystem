package com.example.powerdetection.service;

import com.example.powerdetection.dto.AlertResponse;
import com.example.powerdetection.entity.DetectionHistory;
import com.example.powerdetection.entity.MeterReading;
import com.example.powerdetection.entity.TheftAlert;
import com.example.powerdetection.exception.ResourceNotFoundException;
import com.example.powerdetection.repository.TheftAlertRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class AlertService {
    private final TheftAlertRepository alertRepository;

    public AlertService(TheftAlertRepository alertRepository) {
        this.alertRepository = alertRepository;
    }

    @Transactional(readOnly = true)
    public List<AlertResponse> findAll() {
        return alertRepository.findAllByOrderByCreatedAtDesc().stream().map(this::toResponse).toList();
    }

    @Transactional
    public AlertResponse markReviewed(long id) {
        TheftAlert alert = alertRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Alert " + id + " was not found."));
        if (!alert.isReviewed()) {
            alert.setReviewed(true);
            alert.setReviewedAt(Instant.now());
        }
        return toResponse(alertRepository.save(alert));
    }

    private AlertResponse toResponse(TheftAlert alert) {
        DetectionHistory history = alert.getHistory();
        MeterReading reading = history.getReading();
        return new AlertResponse(
                alert.getId(),
                reading.getConsumer().getId(),
                reading.getConsumer().getName(),
                reading.getConsumer().getMeterNumber(),
                reading.getId(),
                reading.getConsumptionKwh(),
                history.getBaselineKwh(),
                history.getDeviationPercent(),
                history.getReason(),
                alert.getCreatedAt(),
                alert.isReviewed(),
                alert.getReviewedAt());
    }
}
