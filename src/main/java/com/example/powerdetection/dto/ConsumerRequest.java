package com.example.powerdetection.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ConsumerRequest(
        @NotBlank @Size(max = 120) String name,
        @NotBlank @Size(max = 300) String address,
        @NotBlank @Size(max = 60) String meterNumber,
        @Email @Size(max = 254) String ownerEmail) {}
