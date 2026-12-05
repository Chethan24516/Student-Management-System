package com.college.sms.controller;

import com.college.sms.dto.Dtos.*;
import com.college.sms.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService auth;

    public AuthController(AuthService auth) { this.auth = auth; }

    @PostMapping("/register")
    public MessageResponse register(@Valid @RequestBody RegisterRequest r) { return auth.register(r); }

    @PostMapping("/verify-otp")
    public MessageResponse verify(@Valid @RequestBody VerifyOtpRequest r) { return auth.verifyOtp(r); }

    @PostMapping("/resend-otp")
    public MessageResponse resend(@Valid @RequestBody EmailRequest r) { return auth.resendOtp(r.email()); }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest r) { return auth.login(r); }
}
