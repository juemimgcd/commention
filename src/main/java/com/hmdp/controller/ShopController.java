package com.hmdp.controller;

import com.hmdp.dto.Result;
import com.hmdp.dto.ShopCreateDTO;
import com.hmdp.dto.ShopUpdateDTO;
import com.hmdp.entity.Shop;
import com.hmdp.service.ShopService;
import com.hmdp.vo.ShopVO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/shop")
@RequiredArgsConstructor
public class ShopController {

    private final ShopService shopService;

    @GetMapping("/{id}")
    public Result<Shop> queryShopById(@PathVariable("id") Long id) {
        return Result.ok(shopService.queryById(id));
    }

    @PostMapping
    public Result<Void> saveShop(@Valid @RequestBody ShopCreateDTO request) {
        shopService.createShop(request);
        return Result.ok();
    }

    @PutMapping
    public Result<Void> updateShop(@Valid @RequestBody ShopUpdateDTO request) {
        shopService.update(request);
        return Result.ok();
    }

    @GetMapping("/of/type")
    public Result<List<ShopVO>> queryShopByType(
            @RequestParam("typeId") Long typeId,
            @RequestParam(value = "current", defaultValue = "1") @Positive Integer current,
            @RequestParam(value = "x", required = false) Double x,
            @RequestParam(value = "y", required = false) Double y
    ) {
        return Result.ok(shopService.queryShopByType(typeId, current, x, y));
    }

    @GetMapping("/of/name")
    public Result<List<Shop>> queryShopByName(
            @RequestParam(value = "name", required = false) String name,
            @RequestParam(value = "current", defaultValue = "1") @Positive Integer current
    ) {
        return Result.ok(shopService.queryByName(name, current));
    }
}