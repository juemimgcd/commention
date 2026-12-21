package com.hmdp.service;

import com.hmdp.dto.SeckillOrderStatus;

public interface VoucherOrderService {
    Long seckillVoucher(Long voucherId, String requestKey);
    SeckillOrderStatus queryStatus(Long orderId);
}