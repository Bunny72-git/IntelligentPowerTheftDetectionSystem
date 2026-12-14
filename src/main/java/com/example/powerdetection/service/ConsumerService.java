package com.example.powerdetection.service;

import com.example.powerdetection.dto.ConsumerRequest;
import com.example.powerdetection.dto.ConsumerResponse;
import com.example.powerdetection.entity.AppUser;
import com.example.powerdetection.entity.Consumer;
import com.example.powerdetection.exception.DuplicateResourceException;
import com.example.powerdetection.exception.ResourceNotFoundException;
import com.example.powerdetection.repository.ConsumerRepository;
import com.example.powerdetection.repository.MeterReadingRepository;
import com.example.powerdetection.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
public class ConsumerService {
    private final ConsumerRepository consumerRepository;
    private final MeterReadingRepository readingRepository;
    private final UserRepository userRepository;

    public ConsumerService(ConsumerRepository consumerRepository,
                           MeterReadingRepository readingRepository,
                           UserRepository userRepository) {
        this.consumerRepository = consumerRepository;
        this.readingRepository = readingRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<ConsumerResponse> findAll() {
        return consumerRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public ConsumerResponse findById(long id) {
        return toResponse(findConsumer(id));
    }

    @Transactional
    public ConsumerResponse create(ConsumerRequest request) {
        if (consumerRepository.existsByMeterNumber(request.meterNumber().trim())) {
            throw new DuplicateResourceException("A consumer already uses this meter number.");
        }
        Consumer consumer = new Consumer();
        applyRequest(consumer, request);
        return toResponse(consumerRepository.save(consumer));
    }

    @Transactional
    public ConsumerResponse update(long id, ConsumerRequest request) {
        Consumer consumer = findConsumer(id);
        if (consumerRepository.existsByMeterNumberAndIdNot(request.meterNumber().trim(), id)) {
            throw new DuplicateResourceException("A consumer already uses this meter number.");
        }
        applyRequest(consumer, request);
        return toResponse(consumerRepository.save(consumer));
    }

    @Transactional
    public void delete(long id) {
        Consumer consumer = findConsumer(id);
        if (readingRepository.existsByConsumer_Id(id)) {
            throw new DuplicateResourceException(
                    "This consumer has meter readings and cannot be deleted without removing its audit history.");
        }
        consumerRepository.delete(consumer);
    }

    private void applyRequest(Consumer consumer, ConsumerRequest request) {
        consumer.setName(request.name().trim());
        consumer.setAddress(request.address().trim());
        consumer.setMeterNumber(request.meterNumber().trim());
        String ownerEmail = request.ownerEmail();
        if (ownerEmail == null || ownerEmail.isBlank()) {
            consumer.setOwnerUser(null);
            return;
        }
        AppUser owner = userRepository.findByEmail(ownerEmail.trim().toLowerCase(Locale.ROOT))
                .orElseThrow(() -> new ResourceNotFoundException("No registered user matches the owner email."));
        consumer.setOwnerUser(owner);
    }

    private Consumer findConsumer(long id) {
        return consumerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Consumer " + id + " was not found."));
    }

    private ConsumerResponse toResponse(Consumer consumer) {
        String ownerEmail = consumer.getOwnerUser() == null ? null : consumer.getOwnerUser().getEmail();
        return new ConsumerResponse(consumer.getId(), consumer.getName(), consumer.getAddress(),
                consumer.getMeterNumber(), ownerEmail, consumer.getCreatedAt());
    }
}
