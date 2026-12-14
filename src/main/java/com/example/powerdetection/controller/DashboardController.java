package com.example.powerdetection.controller;

import com.example.powerdetection.dto.DashboardResponse;
import com.example.powerdetection.entity.AppUser;
import com.example.powerdetection.exception.ResourceNotFoundException;
import com.example.powerdetection.repository.UserRepository;
import com.example.powerdetection.service.DashboardService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {
    private final UserRepository userRepository;
    private final DashboardService dashboardService;

    public DashboardController(UserRepository userRepository, DashboardService dashboardService) {
        this.userRepository = userRepository;
        this.dashboardService = dashboardService;
    }

    @GetMapping
    DashboardResponse getSummary(@AuthenticationPrincipal String email) {
        AppUser user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("The signed-in user no longer exists."));
        return dashboardService.getSummary(user);
    }
}
