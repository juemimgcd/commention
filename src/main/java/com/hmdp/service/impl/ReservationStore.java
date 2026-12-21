package com.hmdp.service.impl;

import com.hmdp.config.SeckillProperties;
import com.hmdp.dto.SeckillOrderMessage;
import com.hmdp.exception.BusinessException;
import com.hmdp.mapper.SeckillOrderDecisionMapper.Decision;
import com.hmdp.mapper.SeckillOrderDecisionMapper.Outcome;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.hmdp.utils.RedisConstants.*;

@Component
@RequiredArgsConstructor
public class ReservationStore {
    public enum Status { RESERVED, CREATED, REJECTED }

    public record Reservation(SeckillOrderMessage message, Status status, String reason, long createdAt) {
        public boolean terminal() { return status != Status.RESERVED; }
    }

    private static final RedisScript<List> SECKILL_SCRIPT = RedisScript.of(
            new ClassPathResource("seckill.lua"), List.class);
    private static final RedisScript<Long> FINALIZE = script("finalize-order.lua");
    private static final RedisScript<Long> CLAIM = script("claim-outbox.lua");
    private static final RedisScript<Long> SETTLE = script("settle-outbox.lua");
    private static final RedisScript<Long> DEFER = script("defer-index.lua");
    private static final RedisScript<Long> RECOVER = script("recover-pending.lua");
    private final StringRedisTemplate redis;
    private final SeckillProperties config;

    private static RedisScript<Long> script(String path) {
        return RedisScript.of(new ClassPathResource(path), Long.class);
    }

    public Long reserve(Long voucherId, Long userId, Long proposedId, String requestKey) {
        List<String> keys = List.of(SECKILL_STOCK_KEY + voucherId, SECKILL_BUYERS_KEY + voucherId,
                SECKILL_RESERVATION_KEY + proposedId, SECKILL_WINDOW_KEY + voucherId,
                SECKILL_OUTBOX_KEY, SECKILL_PENDING_KEY, SECKILL_READY_KEY + voucherId,
                SECKILL_REQUESTS_KEY + voucherId + ":" + userId);
        List<?> reply = redis.execute(SECKILL_SCRIPT, keys, voucherId.toString(), userId.toString(),
                proposedId.toString(), requestKey, Long.toString(config.getMaxPending()));
        if (reply == null || reply.size() != 2) throw new IllegalStateException("秒杀脚本结果无效");
        String code = String.valueOf(reply.get(0));
        return switch (code) {
            case "0", "2" -> positive(String.valueOf(reply.get(1)));
            case "1" -> throw new BusinessException("库存不足");
            case "3" -> throw new BusinessException("活动尚未就绪或库存待核对，请稍后再试");
            case "4" -> throw new BusinessException("秒杀尚未开始");
            case "5" -> throw new BusinessException("秒杀已结束");
            case "6" -> throw new IllegalStateException("订单 ID 冲突: " + proposedId);
            case "8" -> throw new BusinessException("订单处理中，请稍后重试");
            case "9" -> throw new BusinessException("请求键过多，请使用原请求键或查询已有订单");
            default -> throw new IllegalStateException("未知秒杀结果: " + code);
        };
    }

    private static long positive(String value) {
        long number = Long.parseLong(value);
        if (number <= 0 || !Long.toString(number).equals(value)) {
            throw new IllegalStateException("编号或时间格式异常");
        }
        return number;
    }

    public Reservation find(Long orderId) {
        Map<String, String> fields = redis.<String, String>opsForHash().entries(SECKILL_RESERVATION_KEY + orderId);
        if (fields.isEmpty()) return null;
        var message = new SeckillOrderMessage(positive(fields.get("id")),
                positive(fields.get("userId")), positive(fields.get("voucherId")));
        Status status = Status.valueOf(fields.get("status"));
        String reason = fields.get("reason");
        if (!orderId.equals(message.id())) throw new IllegalStateException("预订编号不符");
        if (status == Status.REJECTED) {
            if ("DB_ALREADY_PURCHASED".equals(reason)) positive(fields.get("existingOrderId"));
            else if (!"DB_STOCK_UNAVAILABLE".equals(reason)) throw new IllegalStateException("拒单原因异常");
        } else if (reason != null && !reason.isEmpty()) {
            throw new IllegalStateException("预订状态和原因不符");
        }
        return new Reservation(message, status, reason, positive(fields.get("createdAt")));
    }

    private long execute(RedisScript<Long> script, List<String> keys, String... args) {
        Long code = redis.execute(script, keys, (Object[]) args);
        if (code == null) throw new IllegalStateException("Redis 脚本未返回结果");
        return code;
    }

    public static boolean sameIdentity(SeckillOrderMessage message, Decision decision) {
        return decision != null && message.id().equals(decision.orderId()) && message.userId().equals(decision.userId())
                && message.voucherId().equals(decision.voucherId());
    }

    public static boolean terminalDecision(Decision decision) {
        return decision != null && (decision.outcome() == Outcome.CREATED || decision.outcome() == Outcome.DB_STOCK_UNAVAILABLE
                || (decision.outcome() == Outcome.DB_ALREADY_PURCHASED && decision.existingOrderId() != null
                && decision.existingOrderId() > 0));
    }

    public void finish(SeckillOrderMessage message, Decision decision) {
        if (!sameIdentity(message, decision) || !terminalDecision(decision)) {
            throw new IllegalStateException("数据库决策与预订身份/状态不一致");
        }
        long code = execute(FINALIZE, List.of(SECKILL_RESERVATION_KEY + message.id(),
                        SECKILL_BUYERS_KEY + message.voucherId(), SECKILL_OUTBOX_KEY, SECKILL_PENDING_KEY),
                message.id().toString(), message.userId().toString(), message.voucherId().toString(), decision.outcome().name(),
                decision.existingOrderId() == null ? "" : decision.existingOrderId().toString());
        if (code != 1 && code != 2) throw new IllegalStateException("终态同步失败 id=" + message.id() + ", code=" + code);
    }

    public static long nowSecond(StringRedisTemplate redis) {
        return redis.execute((org.springframework.data.redis.core.RedisCallback<Long>)
                connection -> connection.serverCommands().time(java.util.concurrent.TimeUnit.SECONDS));
    }

    public Set<String> due(String index, int limit) {
        return redis.opsForZSet().rangeByScore(index, 0, nowSecond(redis), 0, limit);
    }

    public long claim(Long id, String token) {
        return execute(CLAIM, List.of(SECKILL_RESERVATION_KEY + id, SECKILL_OUTBOX_KEY), id.toString(), token, Integer.toString(config.getLeaseSeconds()));
    }

    public long settle(Long id, String token, boolean confirmed) {
        return execute(SETTLE, List.of(SECKILL_RESERVATION_KEY + id, SECKILL_OUTBOX_KEY), id.toString(), token,
                confirmed ? "1" : "0", Integer.toString(config.getRetrySeconds()));
    }

    public void defer(String index, String id, long seconds) {
        execute(DEFER, List.of(index), id, Long.toString(seconds));
    }

    public long recover(SeckillOrderMessage message) {
        return execute(RECOVER, List.of(SECKILL_RESERVATION_KEY + message.id(), SECKILL_PENDING_KEY, SECKILL_OUTBOX_KEY),
                message.id().toString(), message.userId().toString(), message.voucherId().toString());
    }
}