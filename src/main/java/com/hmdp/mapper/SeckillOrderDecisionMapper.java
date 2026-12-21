package com.hmdp.mapper;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface SeckillOrderDecisionMapper {
    enum Outcome { PROCESSING, CREATED, DB_STOCK_UNAVAILABLE, DB_ALREADY_PURCHASED }

    record Decision(Long orderId, Long userId, Long voucherId,
                    Outcome outcome, Long existingOrderId, Boolean redisArchived) {}

    @Insert("""
            INSERT INTO tb_seckill_order_decision
                (order_id, user_id, voucher_id, outcome)
            VALUES (#{orderId}, #{userId}, #{voucherId}, 'PROCESSING')
            ON DUPLICATE KEY UPDATE order_id = tb_seckill_order_decision.order_id
            """)
    int ensureDecision(@Param("orderId") Long orderId,
                       @Param("userId") Long userId,
                       @Param("voucherId") Long voucherId);

    @Select("""
            SELECT order_id AS orderId, user_id AS userId, voucher_id AS voucherId,
                   outcome, existing_order_id AS existingOrderId,
                   (redis_archived_at IS NOT NULL) AS redisArchived
            FROM tb_seckill_order_decision WHERE order_id = #{orderId}
            FOR UPDATE
            """)
    Decision lockDecision(@Param("orderId") Long orderId);

    @Select("""
            SELECT order_id AS orderId, user_id AS userId, voucher_id AS voucherId,
                   outcome, existing_order_id AS existingOrderId,
                   (redis_archived_at IS NOT NULL) AS redisArchived
            FROM tb_seckill_order_decision WHERE order_id = #{orderId}
            """)
    Decision findDecision(@Param("orderId") Long orderId);

    @Update("""
            UPDATE tb_seckill_order_decision
            SET outcome = #{outcome}, existing_order_id = #{existingOrderId,jdbcType=BIGINT}
            WHERE order_id = #{orderId} AND outcome = 'PROCESSING'
            """)
    int finishDecision(@Param("orderId") Long orderId,
                       @Param("outcome") Outcome outcome,
                       @Param("existingOrderId") Long existingOrderId);
}