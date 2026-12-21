package com.hmdp.mapper;

import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface SeckillActivityInitMapper {
    enum State { PENDING, PREPARED, ACTIVE }

    record Task(Long voucherId, Integer initialStock, Long beginSecond,
                Long endSecond, State state) {}

    @Insert("""
            INSERT INTO tb_seckill_activity_init
              (voucher_id, initial_stock, begin_second, end_second, state)
            VALUES (#{id}, #{stock}, #{begin}, #{end}, 'PENDING')
            """)
    int register(@Param("id") Long id, @Param("stock") int stock,
                 @Param("begin") long begin, @Param("end") long end);

    @Select("""
            SELECT voucher_id FROM tb_seckill_activity_init
            WHERE state IN ('PENDING', 'PREPARED') AND next_attempt_at <= NOW()
            ORDER BY next_attempt_at, voucher_id LIMIT #{limit}
            """)
    List<Long> due(@Param("limit") int limit);

    @Select("""
            SELECT voucher_id AS voucherId, initial_stock AS initialStock,
                   begin_second AS beginSecond, end_second AS endSecond, state
            FROM tb_seckill_activity_init WHERE voucher_id = #{id} FOR UPDATE
            """)
    Task lockTask(@Param("id") Long id);

    @Update("""
            UPDATE tb_seckill_activity_init SET state = #{target}, next_attempt_at = NOW()
            WHERE voucher_id = #{id} AND state = #{expected}
            """)
    int transition(@Param("id") Long id, @Param("expected") State expected,
                   @Param("target") State target);

    @Update("""
            UPDATE tb_seckill_activity_init SET next_attempt_at = NOW() + INTERVAL 15 SECOND
            WHERE voucher_id = #{id} AND state IN ('PENDING', 'PREPARED')
            """)
    int defer(@Param("id") Long id);

    @Select("""
            SELECT v.status = 1 AND v.type = 1
                AND UNIX_TIMESTAMP(s.begin_time) = #{beginSecond}
                AND UNIX_TIMESTAMP(s.end_time) = #{endSecond}
                AND s.begin_time < s.end_time
            FROM tb_voucher v JOIN tb_seckill_voucher s ON s.voucher_id = v.id
            WHERE v.id = #{voucherId} FOR UPDATE
            """)
    Boolean listed(Task task);
}