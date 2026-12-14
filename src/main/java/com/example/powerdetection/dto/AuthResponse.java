package com.example.powerdetection.dto;

public record AuthResponse(String accessToken, String tokenType, long expiresInSeconds, String email, String role) {}
