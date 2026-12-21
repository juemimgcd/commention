package com.hmdp.controller;

import com.hmdp.dto.Result;
import com.hmdp.dto.SeckillVoucherDTO;
import com.hmdp.dto.VoucherFormDTO;
import com.hmdp.service.VoucherService;
import com.hmdp.vo.VoucherVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/voucher")
@RequiredArgsConstructor
public class VoucherController {
    private final VoucherService voucherService;

    @PostMapping
    public Result<Long> addVoucher(@jakarta.validation.Valid @RequestBody VoucherFormDTO request) {
        return Result.ok(voucherService.addVoucher(request));
    }

    @PostMapping("/seckill")
    public Result<Long> addSeckillVoucher(@jakarta.validation.Valid @RequestBody SeckillVoucherDTO request) {
        return Result.ok(voucherService.addSeckillVoucher(request));
    }

    @GetMapping("/list/{shopId}")
    public Result<List<VoucherVO>> queryVoucherOfShop(@PathVariable("shopId") Long shopId) {
        return Result.ok(voucherService.queryVoucherOfShop(shopId));
    }
}