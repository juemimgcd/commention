package com.hmdp.service.impl;


import com.hmdp.mapper.FollowMapper;
import com.hmdp.mapper.UserInfoMapper;
import com.hmdp.service.UserInfoService;
import com.hmdp.vo.UserInfoVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UserInfoServiceImpl implements UserInfoService {
    private final UserInfoMapper userInfoMapper;

    private final FollowMapper follows;

    @Override
    public UserInfoVO getProfile(Long userId) {
        var info = userInfoMapper.selectById(userId);
        if (info == null) return null;
        long fans = follows.fans(userId);
        long followee = follows.followee(userId);
        return new UserInfoVO(userId, info.getCity(), info.getIntroduce(), info.getGender(),
                info.getBirthday(), info.getCredits(), info.getLevel(), fans, followee);
    }
}
