package com.example.powerdetection.controller;

import com.example.powerdetection.dto.ReportResponse;
import com.example.powerdetection.entity.AppUser;
import com.example.powerdetection.exception.ResourceNotFoundException;
import com.example.powerdetection.repository.UserRepository;
import com.example.powerdetection.service.ReportService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.YearMonth;

@Validated
@RestController
@RequestMapping("/api/reports")
public class ReportController {
    private final ReportService reportService;
    private final UserRepository userRepository;

    public ReportController(ReportService reportService, UserRepository userRepository) {
        this.reportService = reportService;
        this.userRepository = userRepository;
    }

    @GetMapping("/daily")
    ReportResponse daily(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @AuthenticationPrincipal String email) {
        LocalDate requestedDate = date == null ? LocalDate.now(ZoneOffset.UTC) : date;
        return reportService.generate(requestedDate.toString(),
                requestedDate.atStartOfDay(ZoneOffset.UTC).toInstant(),
                requestedDate.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant(),
                currentUser(email));
    }

    @GetMapping("/monthly")
    ReportResponse monthly(
            @RequestParam @Min(2000) @Max(2200) int year,
            @RequestParam @Min(1) @Max(12) int month,
            @AuthenticationPrincipal String email) {
        YearMonth requestedMonth = YearMonth.of(year, month);
        return reportService.generate(requestedMonth.toString(),
                requestedMonth.atDay(1).atStartOfDay(ZoneOffset.UTC).toInstant(),
                requestedMonth.plusMonths(1).atDay(1).atStartOfDay(ZoneOffset.UTC).toInstant(),
                currentUser(email));
    }

    private AppUser currentUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("The signed-in user no longer exists."));
    }
}
