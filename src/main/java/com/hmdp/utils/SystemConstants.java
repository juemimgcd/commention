package com.hmdp.utils;

import java.time.ZoneId;

public final class SystemConstants {
    private SystemConstants() {}

    public static final String USER_NICK_NAME_PREFIX = "user_";
    public static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");
    public static final int DEFAULT_PAGE_SIZE = 10;
    public static final int SHOP_SEARCH_RADIUS_METERS = 5000;
    public static final int FEED_PAGE_SIZE = 2;
    public static final int BLOG_LIKE_RANK_SIZE = 5;
}