package com.lab.reservation.util;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * 从当前请求里取登录用户信息（由 JwtInterceptor 放入 request attribute）。
 * Service 层不要直接读 HttpServletRequest，用这个工具类解耦。
 */
public final class CurrentUser {
    private CurrentUser() {
    }

    public static Long id() {
        HttpServletRequest req = currentRequest();
        Object v = req == null ? null : req.getAttribute("userId");
        return v == null ? null : (Long) v;
    }

    public static String role() {
        HttpServletRequest req = currentRequest();
        Object v = req == null ? null : req.getAttribute("role");
        return v == null ? null : (String) v;
    }

    public static boolean isTeacherOrAdmin() {
        String role = role();
        return "TEACHER".equals(role) || "ADMIN".equals(role);
    }

    public static boolean isAdmin() {
        return "ADMIN".equals(role());
    }

    private static HttpServletRequest currentRequest() {
        ServletRequestAttributes attrs =
                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        return attrs == null ? null : attrs.getRequest();
    }
}
