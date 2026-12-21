package com.hmdp.service.impl;

import com.hmdp.dto.SeckillOrderMessage;
import com.hmdp.entity.VoucherOrder;
import com.hmdp.mapper.SeckillOrderDecisionMapper.Decision;
import com.hmdp.mapper.SeckillOrderDecisionMapper.Outcome;
import com.hmdp.mapper.SeckillOrderDecisionMapper;
import com.hmdp.mapper.VoucherOrderMapper;
import com.hmdp.service.SeckillVoucherService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class VoucherOrderWriter {
    private final VoucherOrderMapper orderMapper;
    private final SeckillOrderDecisionMapper decisionMapper;
    private final SeckillVoucherService seckillVoucherService;

    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public Decision createVoucherOrder(SeckillOrderMessage message) {
        decisionMapper.ensureDecision(message.id(), message.userId(), message.voucherId());
        Decision decision = decisionMapper.lockDecision(message.id());
        if (decision == null || !message.userId().equals(decision.userId())
                || !message.voucherId().equals(decision.voucherId())) {
            throw new IllegalStateException("订单决策身份冲突: " + message.id());
        }
        if (decision.outcome() != Outcome.PROCESSING) {
            // 重投同一订单：直接返回持久化终态，不重复修改库存。
            return decision;
        }

        // 兼容此前已经创建但没有决策记录的订单，并检查订单 ID 碰撞。
        VoucherOrder existing = orderMapper.selectById(message.id());
        if (existing != null) {
            if (!message.userId().equals(existing.getUserId())
                    || !message.voucherId().equals(existing.getVoucherId())) {
                throw new IllegalStateException("订单主键冲突: " + message.id());
            }
            return finish(message, Outcome.CREATED, null);
        }

        Long existingOrderId = orderMapper.findExistingOrderId(message.userId(), message.voucherId());
        if (existingOrderId != null) {
            return finish(message, Outcome.DB_ALREADY_PURCHASED, existingOrderId);
        }

        // UPDATE ... SET stock = stock - 1 WHERE voucher_id = ? AND stock > 0
        boolean deducted = seckillVoucherService.deductStock(message.voucherId());
        if (!deducted) {
            // 等待库存行锁期间，另一笔同用户同券订单可能已提交。
            // READ_COMMITTED 下重新查询，避免沿用早先的快照误分类。
            Long purchased = orderMapper.findExistingOrderId(message.userId(), message.voucherId());
            if (purchased != null) return finish(message, Outcome.DB_ALREADY_PURCHASED, purchased);
            return finish(message, Outcome.DB_STOCK_UNAVAILABLE, null);
        }

        VoucherOrder order = VoucherOrder.builder()
                .id(message.id())
                .userId(message.userId())
                .voucherId(message.voucherId())
                .payType(1)
                .status(1)
                .build();
        if (orderMapper.insert(order) != 1) {
            throw new IllegalStateException("插入订单失败: " + message.id());
        }
        return finish(message, Outcome.CREATED, null);
    }

    private Decision finish(SeckillOrderMessage message, Outcome outcome, Long existingOrderId) {
        if (decisionMapper.finishDecision(message.id(), outcome, existingOrderId) != 1) {
            throw new IllegalStateException("保存订单决策失败: " + message.id());
        }
        return new Decision(message.id(), message.userId(), message.voucherId(), outcome, existingOrderId, false);
    }
}