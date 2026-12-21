package com.hmdp.mq;

import cn.hutool.json.JSONConfig;
import cn.hutool.json.JSONUtil;
import com.hmdp.config.RabbitMQConfig;
import com.hmdp.dto.SeckillOrderMessage;
import com.hmdp.mapper.SeckillOrderDecisionMapper;
import com.hmdp.service.impl.ReservationStore;
import com.hmdp.service.impl.VoucherOrderWriter;
import com.rabbitmq.client.Channel;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

import static com.hmdp.utils.RedisConstants.ORDER_LOCK_KEY;

@Component
@Slf4j
@RequiredArgsConstructor
public class VoucherOrderListener {
    private static final String WS = "[ \\t\\r\\n]*";
    private static final String FIELD = "\"(?:id|userId|voucherId)\"" + WS + ":" + WS + "[1-9][0-9]{0,18}";
    private static final Pattern ORDER_BODY = Pattern.compile(
            WS + "\\{" + WS + FIELD + "(?:" + WS + "," + WS + FIELD + "){2}" + WS + "}" + WS);

    private final RedissonClient redissonClient;
    private final ReservationStore reservations;
    private final VoucherOrderWriter orderWriter;
    private final SeckillOrderDecisionMapper decisionMapper;
    private final MeterRegistry metrics;

    @RabbitListener(queues = RabbitMQConfig.ORDER_QUEUE)
    public void onMessage(Message raw, Channel channel) throws IOException {
        long tag = raw.getMessageProperties().getDeliveryTag();
        SeckillOrderMessage message;
        try {
            message = readOrder(raw.getBody());
            if (!message.valid()
                    || !message.id().toString().equals(raw.getMessageProperties().getMessageId())) {
                throw new IllegalArgumentException("订单 ID 字段无效");
            }
        } catch (RuntimeException e) {
            metrics.counter("hmdp.seckill.consume", "result", "invalid").increment();
            log.error("非法订单消息 tag={} type={}", tag, e.getClass().getSimpleName());
            channel.basicReject(tag, false); // 格式错误，直接进入死信。
            return;
        }

        long started = System.nanoTime();
        try {
            consume(message);
        } catch (InvalidOrderMessage e) {
            metrics.counter("hmdp.seckill.consume", "result", "invalid").increment();
            log.error("订单消息身份不可信 id={}", message.id(), e);
            channel.basicReject(tag, false);
            return;
        } catch (RuntimeException e) {
            metrics.counter("hmdp.seckill.consume", "result", "retry").increment();
            log.warn("订单处理暂时失败 id={}", message.id(), e);
            backoff(raw);
            // 计入 Quorum Queue 投递次数；超过上限后由 Broker 转入死信。
            channel.basicReject(tag, true);
            return;
        } finally {
            metrics.timer("hmdp.seckill.consume.duration").record(
                    System.nanoTime() - started, java.util.concurrent.TimeUnit.NANOSECONDS);
        }

        // 不要放进上面的业务 try/catch：ACK 发送失败时不再对同一 tag 发送 reject。
        // 连接失效后未确认消息可能被重投，由数据库决策保证幂等。
        channel.basicAck(tag, false);
        metrics.counter("hmdp.seckill.consume", "result", "acked").increment();
    }

    private static SeckillOrderMessage readOrder(byte[] bytes) {
        String body = new String(bytes, StandardCharsets.UTF_8);
        if (!ORDER_BODY.matcher(body).matches()) {
            throw new IllegalArgumentException("订单消息格式错误");
        }
        var json = JSONUtil.parseObj(body, JSONConfig.create().setCheckDuplicate(true));
        return new SeckillOrderMessage(Long.valueOf(json.getStr("id")),
                Long.valueOf(json.getStr("userId")), Long.valueOf(json.getStr("voucherId")));
    }

    private void consume(SeckillOrderMessage message) {
        RLock lock = redissonClient.getLock(ORDER_LOCK_KEY + message.userId() + ":" + message.voucherId());
        if (!lock.tryLock()) {
            throw new IllegalStateException("用户订单锁暂不可用");
        }
        try {
            var reservation = reservations.find(message.id());
            if (reservation == null) {
                var decision = decisionMapper.findDecision(message.id());
                if (ReservationStore.sameIdentity(message, decision)
                        && ReservationStore.terminalDecision(decision)
                        && Boolean.TRUE.equals(decision.redisArchived())) {
                    // 仅有明确、持久的已核实归档证明时，才允许无 Redis 记录直接 ACK。
                    return;
                }
                throw new InvalidOrderMessage("预订缺失且没有可信归档证明，需要核对");
            }
            if (!reservation.message().equals(message)) {
                throw new InvalidOrderMessage("消息与 Redis 预订身份不一致");
            }
            // Redis 已是终态时，必须有对应的持久决策；不允许丢失决策后重新落单。
            if (reservation.terminal()) {
                var decision = decisionMapper.findDecision(message.id());
                if (!ReservationStore.sameIdentity(message, decision) || !ReservationStore.terminalDecision(decision)) {
                    throw new InvalidOrderMessage("Redis 已是终态但数据库决策缺失");
                }
                reservations.finish(message, decision);
                return;
            }
            var decision = orderWriter.createVoucherOrder(message);
            // createVoucherOrder 已跨 Spring 事务代理返回，MySQL 已提交。
            reservations.finish(message, decision);
        } finally {
            lock.unlock();
        }
    }

    private void backoff(Message raw) throws IOException {
        Object count = raw.getMessageProperties().getHeaders().get("x-delivery-count");
        long attempts = count instanceof Number n ? Math.max(0, n.longValue()) : 0;
        long delay = Math.min(5_000L, 250L * (1L << Math.min(attempts, 5L)));
        try {
            Thread.sleep(delay);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("消费线程被中断", e);
        }
    }

    private static final class InvalidOrderMessage extends RuntimeException {
        private InvalidOrderMessage(String message) {
            super(message);
        }
    }
}