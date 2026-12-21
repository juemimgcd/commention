package com.hmdp.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hmdp.dto.ShopCreateDTO;
import com.hmdp.dto.ShopUpdateDTO;
import com.hmdp.entity.Shop;
import com.hmdp.exception.BusinessException;
import com.hmdp.mapper.ShopMapper;
import com.hmdp.mapper.ShopTypeMapper;
import com.hmdp.service.ShopService;
import com.hmdp.utils.CacheClient;
import com.hmdp.utils.SystemConstants;
import com.hmdp.vo.ShopVO;
import lombok.RequiredArgsConstructor;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.data.geo.Distance;
import org.springframework.data.geo.Point;
import org.springframework.data.redis.connection.RedisGeoCommands;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.domain.geo.GeoReference;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;

import static com.hmdp.utils.RedisConstants.*;
import static org.springframework.http.HttpStatus.BAD_REQUEST;

@Service
@RequiredArgsConstructor
public class ShopServiceImpl implements ShopService {
    private final ShopMapper shopMapper;
    private final ShopTypeMapper shopTypeMapper;
    private final StringRedisTemplate stringRedisTemplate;
    private final CacheClient cacheClient;
    private final RedissonClient redisson;

    @Override
    public Shop queryById(Long id) {
        Shop shop = cacheClient.queryWithLogicalExpire(
                SHOP_CACHE_KEY,
                SHOP_LOCK_KEY,
                id,
                Shop.class,
                shopMapper::selectById,
                SHOP_CACHE_TTL,
                SHOP_MISS_TTL
        );

        if (shop == null){
            throw new BusinessException("shop not found");
        }
        return shop;
    }

    @Override
    public void update(ShopUpdateDTO request) {
        validatePoint(request.getX(),request.getY(),true);
        Shop shop = BeanUtil.copyProperties(request,Shop.class);
        long id = request.getId();
        RLock lock = redisson.getLock(SHOP_LOCK_KEY + id);
        lock.lock();

        try {
            Shop before = shopMapper.selectById(id);
            if (before == null) throw new BusinessException("店铺不存在");
            if (shop.getTypeId() != null) requireType(shop.getTypeId());
            if (shopMapper.updateById(shop) == 0 && shopMapper.selectById(id) == null){
                throw new BusinessException("店铺不存在");
            }
            sync(id, before.getTypeId());
        }finally {
            lock.unlock();
        }


    }

    @Override
    public void createShop(ShopCreateDTO request) {
        validatePoint(request.getX(),request.getY(),true);
        requireType(request.getTypeId());

        Shop shop = BeanUtil.copyProperties(request, Shop.class);
        shop.setSold(0);
        shop.setScore(0);
        shop.setComments(0);
        shopMapper.insert(shop);

        RLock lock = redisson.getLock(SHOP_LOCK_KEY + shop.getId());
        lock.lock();
        try{
            sync(shop.getId(), null);
        }finally {
            lock.unlock();
        }

    }
    private void requireType(long typeId) {
        if (shopTypeMapper.selectById(typeId) == null) {
            throw new ResponseStatusException(BAD_REQUEST, "商铺分类不存在");
        }
    }

    private void validatePoint(Double x, Double y, boolean write) {
        if (x == null && y == null) return;
        if (x == null || y == null || !Double.isFinite(x) || !Double.isFinite(y)
                || Math.abs(x) > 180 || Math.abs(y) > 85.05112878 || (write && (x < 0 || y < 0))) {
            throw new ResponseStatusException(BAD_REQUEST, "请检查经纬度");
        }
    }

    private void sync(long id, Long oldType) {
        stringRedisTemplate.delete(SHOP_CACHE_KEY + id);
        Shop saved = shopMapper.selectById(id);
        var geo = stringRedisTemplate.opsForGeo();

        String member = Long.toString(id);
        if (oldType != null && !oldType.equals(saved.getTypeId())){
            geo.remove(SHOP_GEO_KEY + oldType,member);
        }
        geo.add(SHOP_GEO_KEY + saved.getTypeId(),new Point(saved.getX(), saved.getY()), member);
    }

    @Override
    public List<ShopVO> queryShopByType(Long typeId, Integer current, Double x, Double y) {
        validatePoint(x,y,false);
        if (x == null){
            Page<Shop> page = shopMapper.selectPage(new Page<>(current, SystemConstants.DEFAULT_PAGE_SIZE, false),
                    Wrappers.<Shop>lambdaQuery().eq(Shop::getTypeId, typeId).orderByAsc(Shop::getId));
            return BeanUtil.copyToList(page.getRecords(), ShopVO.class);
        }
        long from = (current.longValue() - 1) * SystemConstants.DEFAULT_PAGE_SIZE;
        long end = from + SystemConstants.DEFAULT_PAGE_SIZE;
        var results = stringRedisTemplate.opsForGeo().search(
                SHOP_GEO_KEY + typeId,
                GeoReference.fromCoordinate(x,y),
                new Distance(SystemConstants.SHOP_SEARCH_RADIUS_METERS),
                RedisGeoCommands.GeoSearchCommandArgs.newGeoSearchArgs()
                        .limit(end).sortAscending().includeDistance()

        );
        if (results.getContent().size() <= from){
            return List.of();
        }

        var nearby = results.getContent().subList(Math.toIntExact(from), results.getContent().size());
        List<Long> ids = nearby.stream().map(hit -> Long.valueOf(hit.getContent().getName())).toList();
        Map<Long, Shop> shopById = new HashMap<>();
        for (Shop shop : shopMapper.selectByIds(ids)) {
            shopById.put(shop.getId(), shop);
        }

        List<ShopVO> shops = new ArrayList<>();

        for (var hit: nearby){
            Shop shop = shopById.get(Long.valueOf(hit.getContent().getName()));
            if (shop != null){
                ShopVO item = BeanUtil.copyProperties(shop, ShopVO.class);
                item.setDistance(hit.getDistance().getValue());
                shops.add(item);
            }
        }
        return shops;
    }

    @Override
    public List<Shop> queryByName(String name, Integer current) {
        return shopMapper.selectPage(new Page<>(current, SystemConstants.DEFAULT_PAGE_SIZE, false),
                Wrappers.<Shop>lambdaQuery().like(StrUtil.isNotBlank(name), Shop::getName, name)
                        .orderByAsc(Shop::getId)).getRecords();
    }
}