package com.hmdp.controller;

import com.hmdp.dto.Result;
import com.hmdp.dto.SeckillOrderStatus;
import com.hmdp.service.VoucherOrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/voucher-order")
@RequiredArgsConstructor
public class VoucherOrderController {
    private final VoucherOrderService voucherOrderService;

    @PostMapping("/seckill/{id}")
    public Result<String> seckillVoucher(@PathVariable("id") Long voucherId,
                                         @RequestHeader(value = "Idempotency-Key", required = false) String requestKey) {
        return Result.ok(voucherOrderService.seckillVoucher(voucherId, requestKey).toString());
    }

    @GetMapping("/status/{id}")
    public Result<SeckillOrderStatus> queryStatus(@PathVariable("id") Long orderId) {
        return Result.ok(voucherOrderService.queryStatus(orderId));
    }
}