package com.hmdp.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("tb_voucher")
public class Voucher {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    private Long shopId;

    private String title;

    private String subTitle;

    private String rules;

    // 售价，单位为分。
    private Long payValue;

    // 抵扣金额，单位为分。
    private Long actualValue;

    // 0 普通券，1 秒杀券。
    private Integer type;

    // 1 上架，2 下架，3 过期。
    private Integer status;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}