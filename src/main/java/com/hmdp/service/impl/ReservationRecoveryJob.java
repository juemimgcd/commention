package com.hmdp.service.impl;

import com.hmdp.mapper.SeckillOrderDecisionMapper;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import static com.hmdp.utils.RedisConstants.SECKILL_PENDING_KEY;

@Component
@RequiredArgsConstructor
@Slf4j
public class ReservationRecoveryJob {
    private final ReservationStore reservations;
    private final SeckillOrderDecisionMapper decisionMapper;
    private final MeterRegistry metrics;

    @Scheduled(fixedDelayString = "${hmdp.seckill.recovery-delay-ms}")
    public void recoverExpired() {
        for (String value : reservations.due(SECKILL_PENDING_KEY, 64)) {
            try {
                Long id = Long.parseLong(value);
                var reservation = reservations.find(id);
                if (reservation == null) throw new IllegalStateException("Pending 对应预订丢失");
                var decision = decisionMapper.findDecision(id);
                if (decision != null) {
                    // 数据库有终态时只修复 Redis，绝不再次落单。
                    reservations.finish(reservation.message(), decision);
                    metrics.counter("hmdp.seckill.recovery", "result", "repaired").increment();
                    continue;
                }
                if (reservation.terminal()) throw new IllegalStateException("Redis 终态缺少数据库决策");
                // DB 未发现终态不代表原消息丢失。脚本再次检查身份、状态、时间和额度。
                long code = reservations.recover(reservation.message());
                if (code == 1) {
                    metrics.counter("hmdp.seckill.recovery", "result", "replayed").increment();
                    log.warn("超时预订已安排受控重放 id={}", id);
                } else if (code == -2) {
                    metrics.counter("hmdp.seckill.recovery", "result", "exhausted").increment();
                    log.error("超时预订已耗尽自动重放额度，需要人工处理 id={}", id);
                } else if (code < 0) {
                    throw new IllegalStateException("预订恢复状态异常 code=" + code);
                }
                // code 0 已被其他任务处理；code 2 仍在 Outbox，等待下次检查。
            } catch (RuntimeException e) {
                log.error("预订恢复失败 id={}", value, e);
                metrics.counter("hmdp.seckill.recovery", "result", "failed").increment();
                reservations.defer(SECKILL_PENDING_KEY, value, 30);
            }
        }
    }
}