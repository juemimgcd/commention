package com.hmdp.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hmdp.entity.SeckillVoucher;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface SeckillVoucherMapper extends BaseMapper<SeckillVoucher> {
    @Update("UPDATE tb_seckill_voucher SET stock = stock - 1 WHERE voucher_id = #{voucherId} AND stock > 0")
    int deductStock(long voucherId);

    record ActivityWindow(long beginSecond, long endSecond) {}

    @Select("""
            SELECT UNIX_TIMESTAMP(begin_time) AS beginSecond, UNIX_TIMESTAMP(end_time) AS endSecond
            FROM tb_seckill_voucher WHERE voucher_id = #{voucherId}
            """)
    ActivityWindow findWindow(long voucherId);

}