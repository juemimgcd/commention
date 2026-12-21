package com.hmdp.utils;

import java.time.Duration;

public final class RedisConstants {
    private RedisConstants() {}

    public static final String SHOP_TYPE_CACHE_KEY = "shop:type:cache";
    public static final Duration SHOP_TYPE_CACHE_TTL = Duration.ofMinutes(360);

    public static final String USER_CODE_KEY = "user:code:";
    public static final Duration USER_CODE_TTL = Duration.ofMinutes(2);
    public static final String USER_TOKEN_KEY = "user:token:";
    public static final Duration USER_TOKEN_TTL = Duration.ofMinutes(30);
    public static final String USER_SIGN_KEY = "user:sign:";

    public static final String SHOP_CACHE_KEY = "shop:cache:";
    public static final Duration SHOP_CACHE_TTL = Duration.ofMinutes(30);
    public static final Duration SHOP_MISS_TTL = Duration.ofMinutes(2);
    public static final String SHOP_LOCK_KEY = "shop:lock:";
    public static final String SHOP_GEO_KEY = "shop:geo:";

    public static final String USER_FOLLOW_KEY = "user:follow:";
    public static final Duration USER_FOLLOW_TTL = Duration.ofMinutes(5);

    public static final String BLOG_LIKES_KEY = "blog:likes:";
    public static final Duration BLOG_LIKES_TTL = Duration.ofMinutes(5);
    public static final String BLOG_FEED_KEY = "blog:feed:";

    public static final String SECKILL_STOCK_KEY = "seckill:stock:";
    public static final String SECKILL_WINDOW_KEY = "seckill:window:";
    public static final String SECKILL_READY_KEY = "seckill:ready:";

    public static final String ORDER_ICR_KEY = "order:icr:";
    public static final String SECKILL_BUYERS_KEY = "seckill:buyers:";
    public static final String SECKILL_REQUESTS_KEY = "seckill:requests:";
    public static final String SECKILL_RESERVATION_KEY = "seckill:reservation:";
    public static final String SECKILL_OUTBOX_KEY = "seckill:outbox";
    public static final String SECKILL_PENDING_KEY = "seckill:pending";

    public static final String ORDER_LOCK_KEY = "order:lock:";
}