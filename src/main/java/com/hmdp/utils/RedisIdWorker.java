package com.hmdp.utils;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

@Component
@RequiredArgsConstructor
public class RedisIdWorker {
    // 新版使用独立正数 ID 区间，迁移前必须检查历史订单不占用此区间。
    private static final long VERSION_BIT = 1L << 62;
    private static final long BEGIN_TIMESTAMP = 1767225600L; // 2026-01-01 UTC
    private static final int COUNT_BITS = 32;
    private static final long MAX_TIMESTAMP = (1L << 29) - 1;
    private static final long MAX_COUNT = 0xFFFF_FFFFL;
    private static final DateTimeFormatter DAY =
            DateTimeFormatter.ofPattern("yyyyMMdd").withZone(ZoneOffset.UTC);
    private final StringRedisTemplate redis;

    public Long nextId() {
        Instant now = Instant.now();
        long timestamp = now.getEpochSecond() - BEGIN_TIMESTAMP;
        if (timestamp < 0 || timestamp > MAX_TIMESTAMP) {
            throw new IllegalStateException("订单时间戳超出 v2 范围");
        }
        String key = RedisConstants.ORDER_ICR_KEY + DAY.format(now);
        Long count = redis.opsForValue().increment(key);
        if (count == null || count <= 0 || count > MAX_COUNT) {
            throw new IllegalStateException("订单序列号超出范围");
        }
        return VERSION_BIT | (timestamp << COUNT_BITS) | count;
    }
}