package com.hmdp.service.impl;

import cn.hutool.core.util.StrUtil;
import com.hmdp.config.SeckillProperties;
import com.hmdp.dto.SeckillOrderStatus;
import com.hmdp.exception.BusinessException;
import com.hmdp.mapper.SeckillOrderDecisionMapper.Outcome;
import com.hmdp.mapper.SeckillOrderDecisionMapper;
import com.hmdp.service.VoucherOrderService;
import com.hmdp.utils.RedisIdWorker;
import com.hmdp.utils.UserHolder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;

import static org.springframework.http.HttpStatus.BAD_REQUEST;

@Service
@RequiredArgsConstructor
@Slf4j
public class VoucherOrderServiceImpl implements VoucherOrderService {
    private final RedisIdWorker redisIdWorker;
    private final ReservationStore reservations;
    private final SeckillOrderDecisionMapper decisionMapper;
    private final SeckillProperties config;

    @Override
    public Long seckillVoucher(Long voucherId, String requestKey) {
        if (voucherId <= 0) throw new ResponseStatusException(BAD_REQUEST, "优惠券 ID 无效");
        if (requestKey == null) requestKey = "";
        if (!requestKey.isEmpty() && !requestKey.matches("[A-Za-z0-9._:-]{1,80}")) {
            throw new ResponseStatusException(BAD_REQUEST, "Idempotency-Key 格式无效");
        }
        return reservations.reserve(voucherId, UserHolder.getUser().getId(), redisIdWorker.nextId(), requestKey);
    }

    @Override
    public SeckillOrderStatus queryStatus(Long orderId) {
        if (orderId <= 0) throw new BusinessException("订单不存在");
        Long userId = UserHolder.getUser().getId();
        ReservationStore.Reservation reservation = null;
        RuntimeException redisFailure = null;
        try {
            reservation = reservations.find(orderId);
        } catch (RuntimeException e) {
            // Redis 异常/记录损坏时，数据库已有终态仍可对其所属用户返回。
            redisFailure = e;
            log.warn("读取预订失败 id={}", orderId, e);
        }
        if (reservation != null) {
            if (!userId.equals(reservation.message().userId())) throw new BusinessException("订单不存在");
            if (reservation.terminal() || Instant.now().getEpochSecond() - reservation.createdAt() < config.getStatusDbAfterSeconds()) {
                return new SeckillOrderStatus(orderId.toString(), reservation.status().name(),
                        StrUtil.blankToDefault(reservation.reason(), null));
            }
        }
        // RESERVED 超过阈值或 Redis 不可用/记录缺失：查询 MySQL 权威决策。
        var decision = decisionMapper.findDecision(orderId);
        if (decision != null) {
            if (!userId.equals(decision.userId())) throw new BusinessException("订单不存在");
            if (reservation != null && !ReservationStore.sameIdentity(reservation.message(), decision)) {
                throw new IllegalStateException("预订与数据库身份冲突: " + orderId);
            }
            if (!ReservationStore.terminalDecision(decision)) {
                throw new IllegalStateException("数据库决策异常: " + orderId);
            }
            if (reservation != null) {
                try {
                    // 已有持久终态才允许修复；不重复扣库、不自动增加库存。
                    reservations.finish(reservation.message(), decision);
                } catch (RuntimeException e) {
                    // DB 的终态仍然有效；Pending 恢复任务会继续尝试同步 Redis。
                    log.warn("查询触发终态修复失败 id={}", orderId, e);
                }
            }
            return decision.outcome() == Outcome.CREATED
                    ? new SeckillOrderStatus(orderId.toString(), "CREATED", null)
                    : new SeckillOrderStatus(orderId.toString(), "REJECTED", decision.outcome().name());
        }
        if (reservation != null) return new SeckillOrderStatus(orderId.toString(), "RESERVED", null);
        // Redis 异常时不能确定是否曾预订。不要把依赖故障伪装成不存在。
        if (redisFailure != null) throw new IllegalStateException("订单状态暂不可用", redisFailure);
        throw new BusinessException("订单不存在");
    }
}