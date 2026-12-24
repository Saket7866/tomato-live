package com.example.tomatolive.controller;

import com.example.tomatolive.dto.LoginRequest;
import com.example.tomatolive.dto.LoginResponse;
import com.example.tomatolive.dto.RegisterRequest;
import com.example.tomatolive.dto.RegisterResponse;
import com.example.tomatolive.security.JwtService;
import com.example.tomatolive.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ResponseEntity<RegisterResponse> register(
            @Valid @RequestBody RegisterRequest request) {

        RegisterResponse response = authService.register(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }
    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(
            @Valid @RequestBody LoginRequest request) {

        LoginResponse response = authService.login(request);

        return ResponseEntity.ok(response);
    }
    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> me(
            @AuthenticationPrincipal JwtService.AuthUser authUser) {

        return ResponseEntity.ok(
                new RegisterResponse(authUser.id(), authUser.role())
        );
    }
}