package com.lab.reservation.controller;

import com.lab.reservation.common.Result;
import com.lab.reservation.dto.AuthDto;
import com.lab.reservation.entity.User;
import com.lab.reservation.service.AuthService;
import com.lab.reservation.util.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService authService;
    public AuthController(AuthService authService) { this.authService = authService; }

    @PostMapping("/register")
    public Result<User> register(@Valid @RequestBody AuthDto.RegisterRequest req) {
        return Result.ok(authService.register(req));
    }

    @PostMapping("/login")
    public Result<AuthDto.LoginResponse> login(@Valid @RequestBody AuthDto.LoginRequest req) {
        return Result.ok(authService.login(req));
    }

    @GetMapping("/me")
    public Result<User> me() {
        return Result.ok(authService.me(CurrentUser.id()));
    }
}
