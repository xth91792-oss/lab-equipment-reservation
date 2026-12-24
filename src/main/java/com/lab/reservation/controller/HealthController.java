package com.lab.reservation.controller;

import com.lab.reservation.common.Result;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** 健康检查：不走 JWT 拦截器，部署后 curl 这个接口确认服务起来了 */
@RestController
public class HealthController {
    @GetMapping("/api/health")
    public Result<Map<String, String>> health() {
        return Result.ok(Map.of("status", "UP", "service", "lab-equipment-reservation"));
    }
}
