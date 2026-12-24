package com.lab.reservation;

import com.lab.reservation.common.Result;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 不依赖数据库 / Redis 的纯单元测试。
 * 注意：没有写 @SpringBootTest 的 contextLoads 测试，因为启动 Spring 上下文
 * 需要连 MySQL 和 Redis，CI / 本地无数据库时会失败。
 */
class ResultTest {

    @Test
    void okShouldHaveCode200() {
        Result<String> r = Result.ok("hello");
        assertEquals(200, r.getCode());
        assertEquals("hello", r.getData());
    }

    @Test
    void failShouldCarryMessage() {
        Result<Void> r = Result.fail(400, "库存不足");
        assertEquals(400, r.getCode());
        assertEquals("库存不足", r.getMessage());
    }
}
