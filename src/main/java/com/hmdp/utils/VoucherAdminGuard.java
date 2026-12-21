package com.hmdp.utils;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class VoucherAdminGuard {
    private final Set<Long> adminIds;

    public VoucherAdminGuard(@Value("${hmdp.voucher.admin-user-ids:}") String ids) {
        adminIds = Arrays.stream(ids.split(","))
                .map(String::trim).filter(v -> !v.isEmpty()).map(Long::valueOf)
                .collect(Collectors.toUnmodifiableSet());
    }

    public void requireAdmin() {
        var user = UserHolder.getUser();
        if (user == null || !adminIds.contains(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "无权创建优惠券");
        }
    }
}