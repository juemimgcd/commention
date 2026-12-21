package com.hmdp.dto;

public record SeckillOrderMessage(Long id, Long userId, Long voucherId) {
    public boolean valid() {
        return id != null && id > 0
                && userId != null && userId > 0
                && voucherId != null && voucherId > 0;
    }
}