package com.hmdp.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hmdp.entity.VoucherOrder;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface VoucherOrderMapper extends BaseMapper<VoucherOrder> {
    @Select("""
            SELECT id FROM tb_voucher_order
            WHERE user_id = #{userId} AND voucher_id = #{voucherId}
            """)
    Long findExistingOrderId(@Param("userId") Long userId,
                             @Param("voucherId") Long voucherId);
}