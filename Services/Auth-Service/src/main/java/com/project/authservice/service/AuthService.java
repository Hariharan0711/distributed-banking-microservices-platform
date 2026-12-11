package com.project.authservice.service;

import com.project.authservice.Model.ROLE;
import com.project.authservice.Model.User;
import com.project.authservice.dto.AssignAccountRequest;
import com.project.authservice.dto.AuthResponse;
import com.project.authservice.dto.LoginRequest;
import com.project.authservice.dto.RegisterRequest;
import com.project.authservice.repository.UserRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public void register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new IllegalArgumentException("Email is already registered");
        }

        User user = User.builder()
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .role(ROLE.USER)
                .build();
        userRepository.save(user);

    }

    public AuthResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword())
        );

        User user = (User) authentication.getPrincipal();
        assert user != null;
        String token = jwtService.generateAccessToken(user);

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

        LocalDateTime expiresAt = LocalDateTime.now().plusMinutes(15);
        String formattedExpTime = expiresAt.format(formatter);

        return AuthResponse.builder()
                .accessToken(token)
                .expTime(formattedExpTime)
                .build();


    }

    @Transactional
    public void assignAccountNumber(AssignAccountRequest request) {
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new IllegalArgumentException("User not found with email: " + request.getEmail()));

        user.setAccountNumber(request.getAccountNumber());
        userRepository.save(user);
    }
}