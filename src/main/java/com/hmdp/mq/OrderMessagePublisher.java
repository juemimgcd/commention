package com.hmdp.mq;

import cn.hutool.json.JSONUtil;
import com.hmdp.config.RabbitMQConfig;
import com.hmdp.config.SeckillProperties;
import com.hmdp.dto.SeckillOrderMessage;
import com.hmdp.service.impl.ReservationStore;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static com.hmdp.utils.RedisConstants.SECKILL_OUTBOX_KEY;

@Component
@Slf4j
@RequiredArgsConstructor
public class OrderMessagePublisher {
    private static final int BATCH_SIZE = 32;
    private final SeckillProperties config;
    private final ReservationStore reservations;
    private final RabbitTemplate rabbitTemplate;
    private final MeterRegistry metrics;
    private record Attempt(SeckillOrderMessage message, String token, CorrelationData correlation) {}

    @Scheduled(fixedDelayString = "${hmdp.seckill.publish-delay-ms}")
    public void publishPendingOrders() {
        List<Attempt> batch = new ArrayList<>(BATCH_SIZE);
        try {
            for (String value : reservations.due(SECKILL_OUTBOX_KEY, BATCH_SIZE)) {
                if (Thread.currentThread().isInterrupted()) break;
                Attempt attempt = claim(value);
                if (attempt == null) continue;
                try {
                    send(attempt.message(), attempt.correlation());
                    batch.add(attempt);
                } catch (RuntimeException e) {
                    log.warn("发送异常 id={}", attempt.message().id(), e);
                    settle(attempt, false);
                    // MQ 可能整体不可用；不连续发满整批，已发送的仍在 finally 中结算。
                    break;
                }
            }
        } finally {
            awaitBatch(batch);
        }
    }

    private Attempt claim(String value) {
        try {
            Long orderId = Long.valueOf(value);
            var reservation = reservations.find(orderId);
            if (reservation == null || reservation.terminal()) {
                throw new IllegalStateException("Outbox 与预订状态不符");
            }
            String token = UUID.randomUUID().toString();
            long result = reservations.claim(orderId, token);
            if (result == 0) return null;
            if (result != 1) throw new IllegalStateException("领取异常 code=" + result);
            return new Attempt(reservation.message(), token, new CorrelationData(token));
        } catch (RuntimeException error) {
            log.error("读取或领取失败 id={}", value, error);
            reservations.defer(SECKILL_OUTBOX_KEY, value, 60);
            return null;
        }
    }

    private void send(SeckillOrderMessage order, CorrelationData correlation) {
        MessageProperties properties = new MessageProperties();
        properties.setContentType(MessageProperties.CONTENT_TYPE_JSON);
        properties.setDeliveryMode(MessageDeliveryMode.PERSISTENT);
        properties.setMessageId(order.id().toString());
        String body = JSONUtil.toJsonStr(Map.of(
                "id", order.id(), "userId", order.userId(), "voucherId", order.voucherId()));
        var message = new Message(body.getBytes(StandardCharsets.UTF_8), properties);
        rabbitTemplate.send(RabbitMQConfig.ORDER_EXCHANGE, RabbitMQConfig.ORDER_ROUTING_KEY,
                message, correlation);
    }

    private void awaitBatch(List<Attempt> batch) {
        // 整批共用等待期限；send 本身仍可能耗时。
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(config.getConfirmSeconds());
        for (Attempt a : batch) {
            if (Thread.currentThread().isInterrupted()) return; // 剩余租约到期后恢复
            boolean confirmed = false;
            try {
                var confirm = a.correlation().getFuture().get(
                        Math.max(0L, deadline - System.nanoTime()), TimeUnit.NANOSECONDS);
                if (a.correlation().getReturned() != null) {
                    log.warn("消息无法路由 id={}", a.message().id());
                } else if (!confirm.isAck()) {
                    log.warn("Broker NACK id={}", a.message().id());
                } else {
                    confirmed = true;
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            } catch (ExecutionException | TimeoutException | RuntimeException e) {
                log.warn("投递结果未知 id={}", a.message().id(), e);
            }
            settle(a, confirmed);
        }
    }

    private void settle(Attempt a, boolean confirmed) {
        metrics.counter("hmdp.seckill.publish.confirm", "result", confirmed ? "ok" : "failed").increment();
        try {
            long result = reservations.settle(a.message().id(), a.token(), confirmed);
            String state = result == 0 ? "stale" : (confirmed ? "removed" : "retry");
            metrics.counter("hmdp.seckill.publish.settle", "result", state).increment();
            if (result == 0) log.info("租约已替换或预订已结算 id={}", a.message().id());
        } catch (RuntimeException e) {
            // Redis 不可用时保留租约，稍后到期恢复。不能假装已结算。
            metrics.counter("hmdp.seckill.publish.settle", "result", "failed").increment();
            log.error("Outbox 结算失败 id={}", a.message().id(), e);
        }
    }
}