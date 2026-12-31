package com.zzl.geo.platform.web;

import cn.dev33.satoken.stp.StpUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Set;

/**
 * 门户/管理接口登录态拦截：/portal/** 除公开接口外需 Sa-Token 登录，
 * /portal/admin/** 与 /data/**（数据源手动刷新/状态）另需 ADMIN 角色。
 */
@Component
public class PortalAuthInterceptor implements HandlerInterceptor {

    /** 无需登录的门户接口 */
    private static final Set<String> PUBLIC_URIS = Set.of(
            "/portal/auth/login",
            "/portal/auth/register",
            "/portal/auth/sendCode",
            "/portal/products"
    );

    @Override
    public boolean preHandle(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response, @NonNull Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String uri = request.getRequestURI();
        if (uri.startsWith("/portal/admin/") || uri.startsWith("/data/")) {
            StpUtil.checkLogin();
            StpUtil.checkRole("ADMIN");
        } else if (uri.startsWith("/portal/") && !PUBLIC_URIS.contains(uri)) {
            StpUtil.checkLogin();
        }
        return true;
    }
}
