package com.hmdp.service.impl;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;

import static com.hmdp.utils.RedisConstants.*;

@Component
@Slf4j
public class SeckillMetrics {
    private final StringRedisTemplate redis;
    private final AtomicLong outbox = new AtomicLong();
    private final AtomicLong pending = new AtomicLong();
    private final AtomicLong dueOutbox = new AtomicLong();
    private final AtomicLong duePending = new AtomicLong();
    private final AtomicLong outboxOverdue = new AtomicLong();
    private final AtomicLong pendingOverdue = new AtomicLong();
    private final AtomicLong sampleOk = new AtomicLong();

    public SeckillMetrics(StringRedisTemplate redis, MeterRegistry registry) {
        this.redis = redis;
        gauge(registry, "hmdp.seckill.outbox.size", outbox);
        gauge(registry, "hmdp.seckill.pending.size", pending);
        gauge(registry, "hmdp.seckill.outbox.due", dueOutbox);
        gauge(registry, "hmdp.seckill.pending.due", duePending);
        gauge(registry, "hmdp.seckill.outbox.overdue.seconds", outboxOverdue);
        gauge(registry, "hmdp.seckill.pending.overdue.seconds", pendingOverdue);
        gauge(registry, "hmdp.seckill.metrics.sample.ok", sampleOk);
    }

    private void gauge(MeterRegistry registry, String name, AtomicLong value) {
        Gauge.builder(name, value, AtomicLong::get).register(registry);
    }

    @Scheduled(fixedDelay = 5000)
    public void sample() {
        try {
            long now = ReservationStore.nowSecond(redis);
            var z = redis.opsForZSet();
            outbox.set(require(z.zCard(SECKILL_OUTBOX_KEY)));
            pending.set(require(z.zCard(SECKILL_PENDING_KEY)));
            dueOutbox.set(require(z.count(SECKILL_OUTBOX_KEY, 0, now)));
            duePending.set(require(z.count(SECKILL_PENDING_KEY, 0, now)));
            outboxOverdue.set(overdue(z.rangeWithScores(SECKILL_OUTBOX_KEY, 0, 0), now));
            pendingOverdue.set(overdue(z.rangeWithScores(SECKILL_PENDING_KEY, 0, 0), now));
            sampleOk.set(1);
        } catch (RuntimeException e) {
            // 采样失败的旧数值不可视为当前真值。
            sampleOk.set(0);
            log.warn("秒杀指标采样失败", e);
        }
    }

    private long require(Long value) {
        if (value == null) throw new IllegalStateException("指标采样未返回结果");
        return value;
    }

    private long overdue(Set<ZSetOperations.TypedTuple<String>> entries, long now) {
        if (entries == null) throw new IllegalStateException("指标采样未返回结果");
        if (entries.isEmpty()) return 0;
        Double score = entries.iterator().next().getScore();
        if (score == null) throw new IllegalStateException("ZSet score 缺失");
        return Math.max(0, now - score.longValue());
    }
}