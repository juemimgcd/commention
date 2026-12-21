package com.hmdp.service;

import com.hmdp.dto.ShopCreateDTO;
import com.hmdp.dto.ShopUpdateDTO;
import com.hmdp.entity.Shop;
import com.hmdp.vo.ShopVO;

import java.util.List;

public interface ShopService {

    Shop queryById(Long id);

    void update(ShopUpdateDTO request);

    void createShop(ShopCreateDTO request);

    List<ShopVO> queryShopByType(Long typeId, Integer current, Double x, Double y);
    List<Shop> queryByName(String name, Integer current);
}