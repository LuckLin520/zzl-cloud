package com.zzl.geo.platform.web;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 门户/计费拦截器注册。
 * <p>
 * CORS 统一由 service-gateway 的 globalcors 处理（前端经网关访问本服务），
 * 本服务不再注册 CORS 映射，避免经网关时响应出现重复的 Access-Control-Allow-Origin 头。
 */
@Configuration
@RequiredArgsConstructor
public class PortalCorsConfig implements WebMvcConfigurer {

    private final PortalAuthInterceptor portalAuthInterceptor;
    private final ApiKeyInterceptor apiKeyInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // /data/** 是数据源手动刷新/状态（运维动作），与管理端同权：登录 + ADMIN
        registry.addInterceptor(portalAuthInterceptor).addPathPatterns("/portal/**", "/data/**");
        // 开放 API 计费鉴权（与 Sa-Token 会话体系相互独立）
        registry.addInterceptor(apiKeyInterceptor).addPathPatterns("/ip/**", "/division/**");
    }
}
