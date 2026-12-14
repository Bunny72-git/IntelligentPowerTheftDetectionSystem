package com.example.powerdetection.controller;

import com.example.powerdetection.dto.DetectionHistoryResponse;
import com.example.powerdetection.service.DetectionService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/detection/history")
public class DetectionController {
    private final DetectionService detectionService;

    public DetectionController(DetectionService detectionService) {
        this.detectionService = detectionService;
    }

    @GetMapping
    List<DetectionHistoryResponse> findAll() {
        return detectionService.findAll();
    }
}
