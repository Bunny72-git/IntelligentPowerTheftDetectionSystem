package com.example.powerdetection.service;

import com.example.powerdetection.dto.MeterReadingRequest;
import com.example.powerdetection.dto.MeterReadingResponse;
import com.example.powerdetection.dto.SimulateReadingsRequest;
import com.example.powerdetection.dto.DetectionHistoryResponse;
import com.example.powerdetection.entity.Consumer;
import com.example.powerdetection.entity.DetectionHistory;
import com.example.powerdetection.entity.MeterReading;
import com.example.powerdetection.entity.ReadingSource;
import com.example.powerdetection.exception.ResourceNotFoundException;
import com.example.powerdetection.repository.ConsumerRepository;
import com.example.powerdetection.repository.DetectionHistoryRepository;
import com.example.powerdetection.repository.MeterReadingRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class MeterReadingService {
    private final ConsumerRepository consumerRepository;
    private final MeterReadingRepository readingRepository;
    private final DetectionHistoryRepository historyRepository;
    private final DetectionService detectionService;

    public MeterReadingService(ConsumerRepository consumerRepository,
                               MeterReadingRepository readingRepository,
                               DetectionHistoryRepository historyRepository,
                               DetectionService detectionService) {
        this.consumerRepository = consumerRepository;
        this.readingRepository = readingRepository;
        this.historyRepository = historyRepository;
        this.detectionService = detectionService;
    }

    @Transactional(readOnly = true)
    public List<MeterReadingResponse> findAll() {
        return readingRepository.findAllBy(Sort.by(Sort.Direction.DESC, "recordedAt")).stream()
                .map(reading -> historyRepository.findByReading_Id(reading.getId())
                        .map(history -> toResponse(reading, history))
                        .orElseThrow(() -> new IllegalStateException(
                                "Meter reading " + reading.getId() + " has no detection history.")))
                .toList();
    }

    @Transactional
    public MeterReadingResponse create(MeterReadingRequest request) {
        ReadingSource source = request.source() == null ? ReadingSource.MANUAL : request.source();
        if (source == ReadingSource.SIMULATED) {
            throw new IllegalArgumentException("Use the simulation endpoint to create simulated readings.");
        }
        return record(request.consumerId(), request.consumptionKwh(), request.recordedAt(), source);
    }

    @Transactional
    public List<MeterReadingResponse> simulate(SimulateReadingsRequest request) {
        requireConsumer(request.consumerId());
        java.util.ArrayList<MeterReadingResponse> results = new java.util.ArrayList<>();
        for (int index = 0; index < request.count(); index++) {
            BigDecimal baseline = baselineFor(request.consumerId());
            double variation = 0.85 + ThreadLocalRandom.current().nextDouble(0.30);
            BigDecimal consumption = baseline.multiply(BigDecimal.valueOf(variation))
                    .setScale(3, RoundingMode.HALF_UP);
            boolean includeAnomaly = request.includeAnomaly() && index == request.count() - 1;
            if (includeAnomaly) {
                consumption = baseline.multiply(new BigDecimal("2.5")).setScale(3, RoundingMode.HALF_UP);
            }
            results.add(record(request.consumerId(), consumption, Instant.now(), ReadingSource.SIMULATED));
        }
        return results;
    }

    private MeterReadingResponse record(long consumerId, BigDecimal consumption, Instant recordedAt,
                                        ReadingSource source) {
        Consumer consumer = requireConsumer(consumerId);
        MeterReading reading = new MeterReading();
        reading.setConsumer(consumer);
        reading.setConsumptionKwh(consumption);
        reading.setRecordedAt(recordedAt);
        reading.setSource(source);
        reading = readingRepository.save(reading);
        DetectionHistoryResponse detection = detectionService.analyze(reading);
        return new MeterReadingResponse(
                reading.getId(), consumerId, consumer.getName(), consumer.getMeterNumber(),
                reading.getConsumptionKwh(), reading.getRecordedAt(), source, detection.status(),
                detection.reason(), detection.baselineKwh(), detection.deviationPercent());
    }

    private BigDecimal baselineFor(long consumerId) {
        List<MeterReading> previous = readingRepository.findTop5ByConsumer_IdOrderByRecordedAtDesc(consumerId);
        if (previous.isEmpty()) {
            return new BigDecimal("10.000");
        }
        return previous.stream().map(MeterReading::getConsumptionKwh).reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(previous.size()), 3, RoundingMode.HALF_UP);
    }

    private Consumer requireConsumer(long consumerId) {
        return consumerRepository.findById(consumerId)
                .orElseThrow(() -> new ResourceNotFoundException("Consumer " + consumerId + " was not found."));
    }

    private MeterReadingResponse toResponse(MeterReading reading, DetectionHistory history) {
        return new MeterReadingResponse(
                reading.getId(), reading.getConsumer().getId(), reading.getConsumer().getName(),
                reading.getConsumer().getMeterNumber(), reading.getConsumptionKwh(), reading.getRecordedAt(),
                reading.getSource(), history.getStatus(), history.getReason(),
                history.getBaselineKwh(), history.getDeviationPercent());
    }
}
