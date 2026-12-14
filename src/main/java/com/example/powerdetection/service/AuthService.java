package com.example.powerdetection.service;

import com.example.powerdetection.config.JwtService;
import com.example.powerdetection.dto.AuthResponse;
import com.example.powerdetection.dto.LoginRequest;
import com.example.powerdetection.dto.RegisterRequest;
import com.example.powerdetection.entity.AppUser;
import com.example.powerdetection.entity.UserRole;
import com.example.powerdetection.exception.DuplicateResourceException;
import com.example.powerdetection.exception.InvalidCredentialsException;
import com.example.powerdetection.repository.UserRepository;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class AuthService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager, JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    @Transactional
    public void register(RegisterRequest request) {
        String email = normalizeEmail(request.email());
        if (userRepository.existsByEmail(email)) {
            throw new DuplicateResourceException("An account with this email already exists.");
        }
        AppUser user = new AppUser();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(UserRole.USER);
        userRepository.save(user);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String email = normalizeEmail(request.email());
        try {
            authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(email, request.password()));
        } catch (AuthenticationException exception) {
            throw new InvalidCredentialsException();
        }
        AppUser user = userRepository.findByEmail(email).orElseThrow(InvalidCredentialsException::new);
        return new AuthResponse(
                jwtService.createToken(user.getId(), user.getEmail(), user.getRole()),
                "Bearer",
                jwtService.getExpirationSeconds(),
                user.getEmail(),
                user.getRole().name());
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
