package com.hmdp.interceptor;

import com.hmdp.utils.UserHolder;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.servlet.HandlerInterceptor;

public class LoginInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String path = request.getServletPath();
        boolean open = switch (request.getMethod()) {
            case "POST" -> path.equals("/user/code") || path.equals("/user/login");
            case "GET" -> path.equals("/shop-type/list") || path.matches("/shop/[0-9]+")
                    || path.equals("/shop/of/type") || path.equals("/shop/of/name")
                    || path.equals("/blog/hot") || path.matches("/voucher/list/[0-9]+");
            default -> false;
        };
        if (open || UserHolder.getUser() != null) return true;
        throw new org.springframework.web.server.ResponseStatusException(
                org.springframework.http.HttpStatus.UNAUTHORIZED, "请先登录");
    }
}