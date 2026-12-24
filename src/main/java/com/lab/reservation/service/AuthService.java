package com.lab.reservation.service;

import com.lab.reservation.dto.AuthDto;
import com.lab.reservation.entity.User;

public interface AuthService {
    User register(AuthDto.RegisterRequest req);
    AuthDto.LoginResponse login(AuthDto.LoginRequest req);
    User me(Long userId);
}
