package com.project.authservice.controller;

import com.project.authservice.dto.AssignAccountRequest;
import com.project.authservice.dto.AuthResponse;
import com.project.authservice.dto.LoginRequest;
import com.project.authservice.dto.RegisterRequest;
import com.project.authservice.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    public ResponseEntity<Map<String,String>> register(@Valid @RequestBody RegisterRequest request) {
        authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("message", "User: " + request.getEmail() + " registered successfully"));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }


    @PostMapping("/internal/assign-account")
    public ResponseEntity<Map<String,String>> assignAccountNumber(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody AssignAccountRequest request) {

        if (!jwt.getSubject().equals(request.getEmail())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("message", "Token does not match email"));
        }
        authService.assignAccountNumber(request);
        return ResponseEntity.ok(Map.of("message", "Account number assigned successfully"));
    }



}