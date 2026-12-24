package com.lab.reservation.config;

import com.lab.reservation.exception.BusinessException;
import com.lab.reservation.util.JwtUtil;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * JWT 拦截器：除白名单外，所有 /api/** 请求必须带 Authorization: Bearer <token>。
 * 解析后把 userId / role 放进 request，供 CurrentUser 读取。
 * 注意：这里只做“是否登录”，“是否有权限”由各 Service 按角色再校验。
 */
@Component
public class JwtInterceptor implements HandlerInterceptor {

    private final JwtUtil jwtUtil;

    public JwtInterceptor(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        // OPTIONS 预检请求直接放行（跨域场景）
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String auth = request.getHeader("Authorization");
        if (auth == null || !auth.startsWith("Bearer ")) {
            throw new BusinessException(401, "未登录，请先登录");
        }
        String token = auth.substring(7);
        if (!jwtUtil.isValid(token)) {
            throw new BusinessException(401, "登录已过期，请重新登录");
        }
        Claims claims = jwtUtil.parseToken(token);
        request.setAttribute("userId", Long.valueOf(claims.getSubject()));
        request.setAttribute("username", claims.get("username", String.class));
        request.setAttribute("role", claims.get("role", String.class));
        return true;
    }
}
