package com.hmdp.service;

import com.hmdp.vo.UserInfoVO;

public interface UserInfoService {
    UserInfoVO getProfile(Long userId);

}