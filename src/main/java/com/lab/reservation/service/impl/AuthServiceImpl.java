package com.lab.reservation.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lab.reservation.dto.AuthDto;
import com.lab.reservation.entity.User;
import com.lab.reservation.exception.BusinessException;
import com.lab.reservation.mapper.UserMapper;
import com.lab.reservation.service.AuthService;
import com.lab.reservation.util.JwtUtil;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthServiceImpl implements AuthService {

    private final UserMapper userMapper;
    private final JwtUtil jwtUtil;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public AuthServiceImpl(UserMapper userMapper, JwtUtil jwtUtil) {
        this.userMapper = userMapper;
        this.jwtUtil = jwtUtil;
    }

    @Override
    public User register(AuthDto.RegisterRequest req) {
        // 账号唯一
        Long count = userMapper.selectCount(
                new LambdaQueryWrapper<User>().eq(User::getUsername, req.getUsername()));
        if (count > 0) {
            throw new BusinessException("账号已存在");
        }
        // ADMIN 不允许自助注册，只能由已有管理员在库里直接建（或后台接口）
        String role = req.getRole();
        if (role == null || role.isBlank()) {
            role = "STUDENT";
        }
        if ("ADMIN".equals(role)) {
            throw new BusinessException("管理员账号不允许自助注册");
        }
        if (!"STUDENT".equals(role) && !"TEACHER".equals(role)) {
            throw new BusinessException("角色只能是 STUDENT 或 TEACHER");
        }
        User user = new User();
        user.setUsername(req.getUsername());
        user.setPassword(encoder.encode(req.getPassword()));
        user.setRealName(req.getRealName());
        user.setRole(role);
        user.setPhone(req.getPhone());
        user.setCollege(req.getCollege());
        user.setCreditScore(100);
        user.setStatus(1);
        userMapper.insert(user);
        user.setPassword(null); // 密码密文绝不返回
        return user;
    }

    @Override
    public AuthDto.LoginResponse login(AuthDto.LoginRequest req) {
        User user = userMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getUsername, req.getUsername()));
        if (user == null || !encoder.matches(req.getPassword(), user.getPassword())) {
            throw new BusinessException(401, "账号或密码错误");
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BusinessException(403, "账号已被停用");
        }
        String token = jwtUtil.generateToken(user.getId(), user.getUsername(), user.getRole());
        return new AuthDto.LoginResponse(token, user.getId(), user.getUsername(),
                user.getRealName(), user.getRole(), user.getCreditScore());
    }

    @Override
    public User me(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        user.setPassword(null);
        return user;
    }
}
