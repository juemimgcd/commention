package com.hmdp.utils;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.function.Function;

@Component
@RequiredArgsConstructor
@Slf4j
public class CacheClient {
    private final StringRedisTemplate redis;
    private final RedissonClient redisson;
    private final ThreadPoolTaskExecutor shopRefreshPool;


    public <R, ID> R queryWithLogicalExpire(String prefix, String lockPrefix, ID id, Class<R> type,
                                            Function<ID, R> load, Duration ttl, Duration missTtl) {
        String key = prefix + id;
        String raw = redis.opsForValue().get(key);
        RLock lock = redisson.getLock(lockPrefix + id);

        if (raw == null){
            lock.lock();
            try{
                raw = redis.opsForValue().get(key);
                if (raw == null) return reload(key,id,load,ttl,missTtl);

            }finally {
                lock.unlock();
            }
        }
        if (raw.isEmpty()) return null;

        RedisData cached = JSONUtil.toBean(raw, RedisData.class);
        if (!(cached.getData() instanceof JSONObject data) || cached.getExpireTime() <= 0){
            throw new IllegalStateException("缓存内容不完整 " + key);
        }

        R value = BeanUtil.toBean(data, type);
        if (cached.getExpireTime() > System.currentTimeMillis()) return value;

        String snapshot = raw;
        try{
            shopRefreshPool.execute(() -> {
                if (!lock.tryLock()) return;
                try{
                    if (snapshot.equals(redis.opsForValue().get(key))){
                        reload(key,id,load,ttl,missTtl);
                    }
                }catch (RuntimeException error){
                    log.error("刷新失败 key={}", key, error);
                }finally {
                    lock.unlock();
                }
            });

        } catch (TaskRejectedException busy) {
            log.warn("刷新队列已满或正在关闭 key={}", key);
        }
        return value;


    }

    private <R, ID> R reload(String key, ID id, Function<ID, R> load, Duration ttl, Duration missTtl) {
        R value = load.apply(id);
        if (value == null){
            redis.opsForValue().set(key, "", missTtl);
            return null;
        }
        RedisData data = new RedisData(value, System.currentTimeMillis() + ttl.toMillis());
        redis.opsForValue().set(key,JSONUtil.toJsonStr(data));
        return value;
    }
}