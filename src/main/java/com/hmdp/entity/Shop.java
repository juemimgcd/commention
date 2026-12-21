package com.hmdp.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("tb_shop")
public class Shop {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    private String name;

    private Long typeId;

    // 多个图片地址以逗号分隔。
    private String images;

    private String area;

    private String address;

    // 经度。
    private Double x;

    // 纬度。
    private Double y;

    private Long avgPrice;

    private Integer sold;

    private Integer comments;

    // 评分乘以 10 后保存。
    private Integer score;

    private String openHours;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}