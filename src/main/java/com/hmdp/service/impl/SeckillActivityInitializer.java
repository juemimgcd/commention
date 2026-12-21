package com.hmdp.service.impl;

import com.hmdp.mapper.SeckillActivityInitMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static com.hmdp.mapper.SeckillActivityInitMapper.State.*;
import static com.hmdp.utils.RedisConstants.SECKILL_READY_KEY;
import static com.hmdp.utils.RedisConstants.SECKILL_STOCK_KEY;
import static com.hmdp.utils.RedisConstants.SECKILL_WINDOW_KEY;

@Service
@RequiredArgsConstructor
public class SeckillActivityInitializer {
    private static final RedisScript<Long> INIT = RedisScript.of(
            new ClassPathResource("init-activity.lua"), Long.class);
    private static final RedisScript<Long> ACTIVATE = RedisScript.of(
            new ClassPathResource("activate-activity.lua"), Long.class);
    private final SeckillActivityInitMapper mapper;
    private final StringRedisTemplate redis;

    private List<String> keys(Long id) {
        return List.of(SECKILL_STOCK_KEY + id, SECKILL_WINDOW_KEY + id, SECKILL_READY_KEY + id);
    }

    @Transactional(rollbackFor = Exception.class)
    public void prepare(Long id) {
        var task = mapper.lockTask(id);
        if (task == null || task.state() != PENDING) return;
        Long result = redis.execute(INIT, keys(id), task.initialStock().toString(),
                task.beginSecond().toString(), task.endSecond().toString());
        check(result, id);
        if (mapper.transition(id, PENDING, PREPARED) != 1) {
            throw new IllegalStateException("初始化任务状态冲突: " + id);
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void activate(Long id) {
        var task = mapper.lockTask(id);
        if (task == null || task.state() != PREPARED) return;
        if (!Boolean.TRUE.equals(mapper.listed(task))) {
            throw new IllegalStateException("券未上架或窗口已变化 " + id);
        }
        Long result = redis.execute(ACTIVATE, keys(id), task.beginSecond().toString(),
                task.endSecond().toString(), task.initialStock().toString());
        check(result, id);
        if (mapper.transition(id, PREPARED, ACTIVE) != 1) {
            throw new IllegalStateException("活动开放状态冲突: " + id);
        }
    }

    private void check(Long code, Long id) {
        if (code == null || (code != 1L && code != 2L)) {
            throw new IllegalStateException("活动 Redis 初始化/开放异常，需要核对 id=" + id + ", code=" + code);
        }
    }
}