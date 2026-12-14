package com.example.powerdetection.dto;

import java.time.Instant;

public record ConsumerResponse(
        long id, String name, String address, String meterNumber, String ownerEmail, Instant createdAt) {}
