package com.hmdp.vo;

import java.time.LocalDate;

public record UserInfoVO(Long userId, String city, String introduce, Boolean gender,
                         LocalDate birthday, Integer credits, Integer level, Long fans, Long followee) {}