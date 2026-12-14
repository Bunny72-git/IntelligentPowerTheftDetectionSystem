package com.example.powerdetection.controller;

import com.example.powerdetection.dto.AlertResponse;
import com.example.powerdetection.service.AlertService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/alerts")
public class AlertController {
    private final AlertService alertService;

    public AlertController(AlertService alertService) {
        this.alertService = alertService;
    }

    @GetMapping
    List<AlertResponse> findAll() {
        return alertService.findAll();
    }

    @PatchMapping("/{id}/review")
    AlertResponse markReviewed(@PathVariable long id) {
        return alertService.markReviewed(id);
    }
}
