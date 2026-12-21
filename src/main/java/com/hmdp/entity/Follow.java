package com.hmdp.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("tb_follow")
public class Follow {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    // 发起关注的用户。
    private Long userId;

    // 被关注的用户。
    private Long followUserId;

    private LocalDateTime createTime;
}