package com.hmdp.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.lang.UUID;
import cn.hutool.core.util.PhoneUtil;
import cn.hutool.core.util.RandomUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.hmdp.dto.LoginFormDTO;
import com.hmdp.dto.UserDTO;
import com.hmdp.entity.User;
import com.hmdp.exception.BusinessException;
import com.hmdp.mapper.UserMapper;
import com.hmdp.service.UserService;
import com.hmdp.utils.UserHolder;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.redis.connection.BitFieldSubCommands;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static com.hmdp.utils.RedisConstants.*;
import static com.hmdp.utils.SystemConstants.*;
import static org.springframework.http.HttpStatus.BAD_REQUEST;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService{

    private static final RedisScript<Long> CREATE_SESSION = RedisScript.of("""
            redis.call('HSET', KEYS[1], unpack(ARGV, 2))
            return redis.call('PEXPIRE', KEYS[1], ARGV[1])
            """, Long.class);

    private final UserMapper userMapper;
    private final StringRedisTemplate stringRedisTemplate;

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final RedisScript<Long> CONSUME = RedisScript.of("""
            if redis.call('GET', KEYS[1]) ~= ARGV[1] then return 0 end
            return redis.call('DEL', KEYS[1])
            """, Long.class);


    private void checkPhone(String phone){
        if (phone == null || phone.length() != 11 || !PhoneUtil.isMobile(phone)){
            throw new ResponseStatusException(BAD_REQUEST,"enter a correct number please");
        }
    }



    @Override
    public UserDTO findById(Long userId) {
        return userMapper.findProfile(userId);
    }

    @Override
    public void sendCode(String phone) {
        checkPhone(phone);
        String code = String.format(Locale.ROOT, "%06d", RANDOM.nextInt(1_000_000));
        stringRedisTemplate.opsForValue().set(USER_CODE_KEY + phone, code, USER_CODE_TTL);
    }

    @Override
    public String login(LoginFormDTO loginForm) {
        String phone = loginForm.getPhone();
        checkPhone(phone);

        String code = loginForm.getCode();
        if (code == null || !code.matches("[0-9]{6}")){
            throw new ResponseStatusException(BAD_REQUEST, "请输入六位验证码");
        }
        if (stringRedisTemplate.execute(CONSUME,List.of(USER_CODE_KEY + phone),code) != 1L){
            throw new BusinessException("验证码错误或已失效");
        }

        User user = byPhone(phone);
        return saveSession(user == null ? createUserWithPhone(phone) : user);
    }

    private String saveSession(User user) {
        String token = UUID.randomUUID().toString(true);
        List<String> args = new ArrayList<>(List.of(
                Long.toString(USER_TOKEN_TTL.toMillis()),"id",user.getId().toString()
        ));
        if (user.getNickName() != null) {
            args.add("nickName");
            args.add(user.getNickName());
        }
        if (user.getIcon() != null) {
            args.add("icon");
            args.add(user.getIcon());
        }

        long saved = stringRedisTemplate.execute(CREATE_SESSION,List.of(USER_TOKEN_KEY + token),args.toArray());
        if (saved != 1L){
            throw new IllegalStateException("会话期限设置失败");
        }
        return token;
    }
    private User createUserWithPhone(String phone) {
        User user = User.builder()
                .phone(phone)
                .nickName(USER_NICK_NAME_PREFIX + RandomUtil.randomString(10))
                .build();
        try {
            userMapper.insert(user);
            return user;
        } catch (DuplicateKeyException conflict) {
            User winner = byPhone(phone);
            if (winner == null) throw conflict;
            return winner;
        }
    }

    @Override
    public void logout(String token) {
        stringRedisTemplate.delete(USER_TOKEN_KEY + token);
    }

    @Override
    public void sign() {
        LocalDate now = LocalDate.now(BUSINESS_ZONE);
        stringRedisTemplate.opsForValue().setBit(signKey(now),now.getDayOfMonth()-1,true);
    }

    private String signKey(LocalDate day) {
        return USER_SIGN_KEY + UserHolder.getUser().getId() + ":" + day.format(DateTimeFormatter.ofPattern("yyyyMM"));
    }

    @Override
    public int signCount() {
        LocalDate now = LocalDate.now(BUSINESS_ZONE);
        String key = signKey(now);
        int datOfMonth = now.getDayOfMonth();

        List<Long> result = stringRedisTemplate.opsForValue().bitField(key, BitFieldSubCommands.create()
                .get(BitFieldSubCommands.BitFieldType.unsigned(datOfMonth)).valueAt(0));

        long bits = result.getFirst();
        int count = 0;

        while ((bits & 1L) != 0){
            count++;
            bits >>>= 1;
        }
        return count;
    }

    private User byPhone(String phone) {
        return userMapper.selectOne(Wrappers.<User>lambdaQuery()
                .select(User::getId, User::getNickName, User::getIcon).eq(User::getPhone, phone));
    }
}
