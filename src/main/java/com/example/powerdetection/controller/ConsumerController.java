package com.example.powerdetection.controller;

import com.example.powerdetection.dto.ConsumerRequest;
import com.example.powerdetection.dto.ConsumerResponse;
import com.example.powerdetection.service.ConsumerService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/consumers")
public class ConsumerController {
    private final ConsumerService consumerService;

    public ConsumerController(ConsumerService consumerService) {
        this.consumerService = consumerService;
    }

    @GetMapping
    List<ConsumerResponse> findAll() {
        return consumerService.findAll();
    }

    @GetMapping("/{id}")
    ConsumerResponse findById(@PathVariable long id) {
        return consumerService.findById(id);
    }

    @PostMapping
    ResponseEntity<ConsumerResponse> create(@Valid @RequestBody ConsumerRequest request) {
        ConsumerResponse created = consumerService.create(request);
        return ResponseEntity.created(URI.create("/api/consumers/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    ConsumerResponse update(@PathVariable long id, @Valid @RequestBody ConsumerRequest request) {
        return consumerService.update(id, request);
    }

    @DeleteMapping("/{id}")
    ResponseEntity<Void> delete(@PathVariable long id) {
        consumerService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
