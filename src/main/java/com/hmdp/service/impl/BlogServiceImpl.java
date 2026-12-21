package com.hmdp.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollStreamUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hmdp.dto.BlogCreateDTO;
import com.hmdp.dto.ScrollResult;
import com.hmdp.dto.UserDTO;
import com.hmdp.entity.Blog;
import com.hmdp.exception.BusinessException;
import com.hmdp.mapper.BlogMapper;
import com.hmdp.mapper.FollowMapper;
import com.hmdp.mapper.ShopMapper;
import com.hmdp.mapper.UserMapper;
import com.hmdp.service.BlogService;
import com.hmdp.service.UploadService;
import com.hmdp.utils.RedisConstants;
import com.hmdp.utils.SystemConstants;
import com.hmdp.utils.UserHolder;
import com.hmdp.vo.BlogVO;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;

import static com.hmdp.utils.SystemConstants.*;
import static org.springframework.http.HttpStatus.BAD_REQUEST;

@Service
@RequiredArgsConstructor
public class BlogServiceImpl implements BlogService {
    private final ShopMapper shops;
    private final UploadService uploads;
    private final TransactionTemplate transactions;
    private final BlogMapper blogMapper;
    private final UserMapper userMapper;
    private final FollowMapper followMapper;
    private final StringRedisTemplate stringRedisTemplate;
    private static final RedisScript<Long> CACHE_RANK = RedisScript.of("""
            redis.call('ZADD', KEYS[1], unpack(ARGV, 2))
            return redis.call('EXPIRE', KEYS[1], ARGV[1])
            """, Long.class);

    @Override
    public List<BlogVO> queryHotBlog(Integer current) {
        UserDTO viewer = UserHolder.getUser();
        Page<BlogVO> page = new Page<>(current, DEFAULT_PAGE_SIZE, false);
        return blogMapper.hotPage(page,viewer == null ? null : viewer.getId());
    }

    @Override
    public BlogVO queryBlogById(Long id) {
        UserDTO viewer = UserHolder.getUser();
        BlogVO detail = blogMapper.findDetail(id, viewer.getId());
        if (detail == null){
            throw new BusinessException("blog not found");
        }
        return detail;
    }

    @Override
    @Transactional
    public void likeBlog(Long id) {
        long userId = UserHolder.getUser().getId();
        if (blogMapper.lockBlog(id) == null){
            throw new BusinessException("blog not found");
        }
        boolean remove = blogMapper.removeLike(id, userId) > 0;
        if (!remove){
            blogMapper.addLike(id,userId,System.currentTimeMillis());
        }
        blogMapper.changeLikeCount(id,remove ? -1 : 1);
        stringRedisTemplate.delete(RedisConstants.BLOG_LIKES_KEY + id);
    }

    @Override
    public List<UserDTO> queryBlogLikesById(Long id) {
        String key = RedisConstants.BLOG_LIKES_KEY + id;
        Set<String> members = stringRedisTemplate.opsForZSet().range(key, 0, BLOG_LIKE_RANK_SIZE - 1);
        if (members.isEmpty()){
            members = transactions.execute(status -> rebuildRank(id,key));
        }
        List<Long> ids = members.stream()
                .filter(member -> !"_".equals(member))
                .map(Long::valueOf).toList();
        if (ids.isEmpty()) return List.of();
        Map<Long, UserDTO> result = CollStreamUtil.toIdentityMap(userMapper.findProfiles(ids), UserDTO::getId);
        return ids.stream().map(result::get).filter(Objects::nonNull).toList();
    }

    private Set<String> rebuildRank(long id, String key) {
        if (blogMapper.lockBlog(id) == null) throw new BusinessException("blog not found");
        Set<String> current = stringRedisTemplate.opsForZSet().range(key, 0, BLOG_LIKE_RANK_SIZE - 1);
        if (!current.isEmpty()) return current;
        Set<String> members = new LinkedHashSet<>();
        List<String> args = new ArrayList<>();
        args.add(Long.toString(RedisConstants.BLOG_LIKES_TTL.toSeconds()));
        for (var like: blogMapper.firstLikes(id, BLOG_LIKE_RANK_SIZE)){
            args.add(Long.toString(like.score()));
            args.add(like.member());
            members.add(like.member());
        }
        if (members.isEmpty()) args.addAll(List.of("0","_"));
        stringRedisTemplate.execute(CACHE_RANK, List.of(key), args.toArray());
        return members;

    }



    @Override
    public Long saveBlog(BlogCreateDTO request) {
        if (shops.selectById(request.getShopId()) == null) throw new BusinessException("店铺不存在");
        String[] images = request.getImages().split(",", -1);
        if (images.length > 9) throw new ResponseStatusException(BAD_REQUEST, "最多九张图");
        for (String name: images) uploads.requireOwned(name);
        Blog blog = BeanUtil.copyProperties(request, Blog.class);
        blog.setUserId(UserHolder.getUser().getId());
        blog.setLiked(0);
        blog.setComments(0);
        blogMapper.insert(blog);

        long timestampMills = System.currentTimeMillis();
        for (long reader: followMapper.fanIds(blog.getUserId())){
            stringRedisTemplate.opsForZSet().add(RedisConstants.BLOG_FEED_KEY + reader,
                    blog.getId().toString(),timestampMills);
        }
        return blog.getId();
    }

    @Override
    public ScrollResult<BlogVO> queryBlogOfFollow(Long max, Integer offset) {
        long userId = UserHolder.getUser().getId();
        String key = RedisConstants.BLOG_FEED_KEY + userId;
        Set<ZSetOperations.TypedTuple<String>> entries = stringRedisTemplate.opsForZSet().reverseRangeByScoreWithScores(
                key, 0, max, offset, FEED_PAGE_SIZE
        );
        if (entries.isEmpty()){
            return new ScrollResult<>(List.of(),0L,0);
        }
        List<Long> ids = new ArrayList<>();
        long minTime = max;
        int nextOffset = offset;
        for (var entry: entries){
            ids.add(Long.valueOf(entry.getValue()));
            long time = entry.getScore().longValue();
            if (time != minTime) {
                minTime = time;
                nextOffset = 0;
            }
            nextOffset++;
        }
        var byId = CollStreamUtil.toIdentityMap(blogMapper.feedBlogs(ids, userId), BlogVO::getId);
        var blogs = ids.stream().map(byId::get).filter(Objects::nonNull).toList();
        return new ScrollResult<>(blogs, minTime, nextOffset);
    }

    @Override
    public List<Blog> queryByUser(Long userId, Integer current) {
        var blogs = blogMapper.selectPage(new Page<Blog>(current, DEFAULT_PAGE_SIZE, false),
                Wrappers.<Blog>lambdaQuery().eq(Blog::getUserId, userId)
                        .orderByDesc(Blog::getId)).getRecords();
        for (Blog blog : blogs) {
            if (blog.getComments() == null) blog.setComments(0);
        }
        return blogs;
    }
}