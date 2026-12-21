package com.hmdp.service.impl;

import cn.hutool.core.collection.CollStreamUtil;
import cn.hutool.core.lang.hash.Hash;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.hmdp.dto.UserDTO;
import com.hmdp.entity.Follow;
import com.hmdp.exception.BusinessException;
import com.hmdp.mapper.FollowMapper;
import com.hmdp.mapper.UserMapper;
import com.hmdp.service.FollowService;
import com.hmdp.utils.UserHolder;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.*;

import static com.hmdp.utils.RedisConstants.*;

@Service
@RequiredArgsConstructor
public class FollowServiceImpl implements FollowService {
    private final FollowMapper followMapper;
    private static final List<String> CACHE_MISS = List.of("CACHE_MISS");
    private static final RedisScript<List> CACHED_INTERSECTION = RedisScript.of("""
            if redis.call('EXISTS', KEYS[1], KEYS[2]) == 2 then
                return redis.call('SINTER', KEYS[1], KEYS[2])
            end
            return {'CACHE_MISS'}
            """, List.class);

    private static final RedisScript<Long> FILL = RedisScript.of("""
            redis.call('SADD', KEYS[1], unpack(ARGV, 2))
            return redis.call('EXPIRE', KEYS[1], ARGV[1])
            """, Long.class);

    private final TransactionTemplate transactions;
    private final StringRedisTemplate stringRedisTemplate;
    private final UserMapper userMapper;

    @Override
    @Transactional
    public void follow(Long followUserId, Boolean isFollow) {
        long userId = UserHolder.getUser().getId();
        if (userId == followUserId) throw new BusinessException("you can't follow yourself");
        if (followMapper.lockOwners(userId, followUserId).size() != 2) {
            throw new BusinessException("user not found");
        }
        if (isFollow) {
            followMapper.ensureFollow(userId,followUserId);
        }else{
            followMapper.delete(Wrappers.<Follow>lambdaQuery()
                    .eq(Follow::getUserId,userId)
                    .eq(Follow::getFollowUserId, followUserId));
        }
        stringRedisTemplate.delete(USER_FOLLOW_KEY + userId);
    }

    @Override
    public boolean isFollow(Long followUserId) {
        long userId = UserHolder.getUser().getId();
        Long count = followMapper.selectCount(Wrappers.<Follow>lambdaQuery()
                .eq(Follow::getUserId, userId)
                .eq(Follow::getFollowUserId, followUserId));

        return count > 0;
    }

    @Override
    public List<UserDTO> followCommons(Long id) {
        Long userId = UserHolder.getUser().getId();
        List<String> keys = List.of(USER_FOLLOW_KEY + userId, USER_FOLLOW_KEY + id);
        Collection<?> members = stringRedisTemplate.execute(CACHED_INTERSECTION, keys);
        if (CACHE_MISS.equals(members)){
            members = transactions.execute(status -> rebuildIntersection(userId,id,keys));
        }
        List<Long> ids = members.stream().filter(m -> !"_".equals(m)).map(String.class::cast)
                .map(Long::valueOf).toList();
        return ids.isEmpty() ? List.of() : userMapper.findProfiles(ids);
    }

    private Collection<?> rebuildIntersection(long userId, long otherId, List<String> keys){
        for (Long owner : followMapper.lockOwners(userId, otherId)) {
            String key = USER_FOLLOW_KEY + owner;
            if (!stringRedisTemplate.hasKey(key)) {
                List<String> targets = followMapper.targets(owner);
                List<String> args = new ArrayList<>();
                args.add(Long.toString(USER_FOLLOW_TTL.toSeconds()));
                if (targets.isEmpty()) args.add("_");
                else args.addAll(targets);
                stringRedisTemplate.execute(FILL,List.of(key),args.toArray());
            }
        }
        Collection<?> members = stringRedisTemplate.execute(CACHED_INTERSECTION, keys);
        if (!CACHE_MISS.equals(members)) return members;

        var common = new HashSet<>(followMapper.targets(userId));
        common.retainAll(new HashSet<>(followMapper.targets(otherId)));
        return common;
    }

}