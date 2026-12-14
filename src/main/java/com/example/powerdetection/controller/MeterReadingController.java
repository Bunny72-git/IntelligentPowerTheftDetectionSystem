package com.example.powerdetection.controller;

import com.example.powerdetection.dto.MeterReadingRequest;
import com.example.powerdetection.dto.MeterReadingResponse;
import com.example.powerdetection.dto.SimulateReadingsRequest;
import com.example.powerdetection.service.MeterReadingService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/readings")
public class MeterReadingController {
    private final MeterReadingService readingService;

    public MeterReadingController(MeterReadingService readingService) {
        this.readingService = readingService;
    }

    @GetMapping
    List<MeterReadingResponse> findAll() {
        return readingService.findAll();
    }

    @PostMapping
    ResponseEntity<MeterReadingResponse> create(@Valid @RequestBody MeterReadingRequest request) {
        MeterReadingResponse created = readingService.create(request);
        return ResponseEntity.created(URI.create("/api/readings/" + created.id())).body(created);
    }

    @PostMapping("/simulate")
    List<MeterReadingResponse> simulate(@Valid @RequestBody SimulateReadingsRequest request) {
        return readingService.simulate(request);
    }
}
