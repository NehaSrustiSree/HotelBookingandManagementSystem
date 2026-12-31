package com.hotel.booking.controller;

import com.hotel.booking.dto.ApiDtos.AuthResponse;
import com.hotel.booking.dto.ApiDtos.LoginRequest;
import com.hotel.booking.dto.ApiDtos.RegisterRequest;
import com.hotel.booking.dto.ApiDtos.ForgotPasswordRequest;
import com.hotel.booking.dto.ApiDtos.ResetPasswordRequest;
import com.hotel.booking.service.AuthService;
import com.hotel.booking.service.PasswordResetService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService authService;
    private final PasswordResetService passwordResetService;

    public AuthController(AuthService authService, PasswordResetService passwordResetService) {
        this.authService = authService;
        this.passwordResetService = passwordResetService;
    }

    @PostMapping("/register")
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/forgot-password")
    public java.util.Map<String, String> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        return java.util.Map.of("message", passwordResetService.request(request));
    }

    @PostMapping("/reset-password")
    public java.util.Map<String, String> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        passwordResetService.reset(request);
        return java.util.Map.of("message", "Password has been reset. You can now sign in.");
    }
}
