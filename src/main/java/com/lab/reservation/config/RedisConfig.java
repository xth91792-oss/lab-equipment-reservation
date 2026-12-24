package com.lab.reservation.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;

/**
 * Redis 配置：用 StringRedisTemplate 就够了。
 * 本项目 Redis 只做两件事：
 *  1. 预约分布式锁（SET NX EX，防同一设备同一时段并发重复预约）
 *  2. （可扩展）热点设备缓存
 */
@Configuration
public class RedisConfig {
    @Bean
    public StringRedisTemplate stringRedisTemplate(RedisConnectionFactory factory) {
        return new StringRedisTemplate(factory);
    }
}
