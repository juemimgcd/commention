package com.hmdp.interceptor;

import cn.hutool.core.util.StrUtil;
import com.hmdp.dto.UserDTO;
import com.hmdp.utils.RedisConstants;
import com.hmdp.utils.UserHolder;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Map;

@lombok.RequiredArgsConstructor
public class RefreshTokenInterceptor implements HandlerInterceptor {
    private final StringRedisTemplate stringRedisTemplate;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String token = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (StrUtil.isBlank(token)) {
            return true;
        }
        String tokenKey = RedisConstants.USER_TOKEN_KEY + token;
        Map<String, String> fields = stringRedisTemplate.<String, String>opsForHash().entries(tokenKey);
        if (fields.isEmpty()) {
            return true;
        }

        UserDTO user = new UserDTO();
        user.setId(Long.valueOf(fields.get("id")));
        if (user.getId() <= 0) throw new IllegalStateException("会话用户编号损坏");
        user.setNickName(fields.get("nickName"));
        user.setIcon(fields.get("icon"));
        if (Boolean.TRUE.equals(stringRedisTemplate.expire(tokenKey, RedisConstants.USER_TOKEN_TTL))) {
            UserHolder.saveUser(user);
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) throws Exception {
        UserHolder.removeUser();
    }
}